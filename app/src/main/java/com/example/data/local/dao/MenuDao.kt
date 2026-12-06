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

data class OpnameProdukEntry(
    val menuId: Long,
    val stokFisik: Double
)

@Dao
interface MenuDao {

    @Transaction
    @Query("SELECT * FROM menu WHERE isActive = 1 ORDER BY kategori ASC, nama ASC")
    fun getAllMenuWithResep(): Flow<List<MenuWithResep>>

    @Transaction
    @Query("SELECT * FROM menu WHERE id = :menuId")
    suspend fun getMenuWithResepById(menuId: Long): MenuWithResep?

    @Query("SELECT * FROM menu ORDER BY id ASC")
    suspend fun getAllMenusOnce(): List<Menu>

    @Transaction
    @Query("SELECT * FROM menu ORDER BY id ASC")
    suspend fun getAllMenusWithResepOnce(): List<MenuWithResep>

    @Query("SELECT * FROM menu WHERE LOWER(TRIM(nama)) = LOWER(TRIM(:nama)) LIMIT 1")
    suspend fun getMenuByNamaIgnoreCase(nama: String): Menu?

    @Query("SELECT * FROM menu WHERE id = :menuId")
    suspend fun getMenuById(menuId: Long): Menu?

    @Query("SELECT * FROM menu WHERE cloudId != '' AND LOWER(cloudId) = LOWER(:cloudId) LIMIT 1")
    suspend fun getMenuByCloudId(cloudId: String): Menu?

    @Query("UPDATE menu SET cloudId = :cloudId WHERE id = :menuId")
    suspend fun updateMenuCloudId(menuId: Long, cloudId: String)

    @Transaction
    @Query("SELECT * FROM add_on WHERE isActive = 1 ORDER BY nama ASC")
    fun getAllAddOnWithResep(): Flow<List<AddOnWithResep>>

    @Transaction
    @Query("SELECT * FROM add_on WHERE id IN (:ids)")
    suspend fun getAddOnsWithResepByIds(ids: List<Long>): List<AddOnWithResep>

    @Query("SELECT * FROM add_on ORDER BY id ASC")
    suspend fun getAllAddOnsOnce(): List<AddOn>

    @Transaction
    @Query("SELECT * FROM add_on ORDER BY id ASC")
    suspend fun getAllAddOnsWithResepOnce(): List<AddOnWithResep>

    @Query("SELECT * FROM add_on WHERE id = :addOnId")
    suspend fun getAddOnById(addOnId: Long): AddOn?

    @Query("SELECT * FROM resep_menu ORDER BY id ASC")
    suspend fun getAllResepMenuOnce(): List<ResepMenu>

    @Query("SELECT * FROM resep_add_on ORDER BY id ASC")
    suspend fun getAllResepAddOnOnce(): List<ResepAddOn>

    @Query("SELECT * FROM menu_add_on_cross_ref")
    suspend fun getAllMenuAddOnCrossRefOnce(): List<MenuAddOnCrossRef>

    @Insert
    suspend fun insertMenu(menu: Menu): Long

    @Update
    suspend fun updateMenu(menu: Menu)

    @Delete
    suspend fun deleteMenu(menu: Menu)

    @Query("UPDATE menu SET stokLangsung = :stokBaru, hppLangsung = :hppBaru, stokMinimumLangsung = :stokMinimumBaru, updatedAt = :updatedAt WHERE id = :menuId")
    suspend fun updateStokDanHppDanMinimumProdukJadi(
        menuId: Long,
        stokBaru: Double,
        hppBaru: Long,
        stokMinimumBaru: Double,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE menu SET stokLangsung = :stokBaru, updatedAt = :updatedAt WHERE id = :menuId")
    suspend fun updateStokLangsung(menuId: Long, stokBaru: Double, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE menu SET is_available = :isAvailable, updatedAt = :updatedAt WHERE id = :menuId")
    suspend fun updateMenuAvailability(
        menuId: Long,
        isAvailable: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Transaction
    suspend fun updateProdukJadiStok(
        menuId: Long,
        nama: String,
        stokBaru: Double,
        hppBaru: Long,
        stokMinimumBaru: Double
    ): Menu = MenuDaoTxHelper.updateProdukJadiStok(
        dao = this,
        menuId = menuId,
        nama = nama,
        stokBaru = stokBaru,
        hppBaru = hppBaru,
        stokMinimumBaru = stokMinimumBaru
    )

    @Insert
    suspend fun insertLogWaste(logWaste: LogWaste): Long

    @Insert
    suspend fun insertLogStok(logStok: LogStok): Long

    @Insert
    suspend fun insertResepMenu(resepList: List<ResepMenu>)

    @Query("DELETE FROM resep_menu WHERE menuId = :menuId")
    suspend fun deleteResepMenuByMenuId(menuId: Long)

    @Query("DELETE FROM resep_menu WHERE menuId = :menuId AND bahanId = :bahanId")
    suspend fun deleteResepMenuItem(menuId: Long, bahanId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMenuAddOnRefs(refs: List<MenuAddOnCrossRef>)

    @Query("DELETE FROM menu_add_on_cross_ref WHERE menuId = :menuId")
    suspend fun deleteMenuAddOnRefsByMenuId(menuId: Long)

    @Query("DELETE FROM menu_add_on_cross_ref WHERE addOnId = :addOnId")
    suspend fun deleteMenuAddOnRefsByAddOnId(addOnId: Long)

    @Query("DELETE FROM menu_add_on_cross_ref WHERE menuId = :menuId AND addOnId = :addOnId")
    suspend fun deleteMenuAddOnRef(menuId: Long, addOnId: Long)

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

    @Query("DELETE FROM resep_add_on WHERE addOnId = :addOnId AND bahanId = :bahanId")
    suspend fun deleteResepAddOnItem(addOnId: Long, bahanId: Long)

    @Query("DELETE FROM menu_add_on_cross_ref")
    suspend fun deleteAllMenuAddOnRefs()

    @Query("DELETE FROM resep_menu")
    suspend fun deleteAllResepMenu()

    @Query("DELETE FROM resep_add_on")
    suspend fun deleteAllResepAddOn()

    @Query("DELETE FROM menu")
    suspend fun deleteAllMenus()

    @Query("DELETE FROM add_on")
    suspend fun deleteAllAddOns()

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
    ): Long = MenuDaoTxHelper.saveMenuWithResep(
        dao = this,
        params = SaveMenuParams(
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
    )

    /**
     * Menambah stok Produk Jadi (tanpa racikan) dan menghitung ulang rata-rata harga modal
     * menggunakan Weighted Average Cost jika harga beli per pcs berubah.
     */
    @Transaction
    suspend fun restockProdukJadi(
        menuId: Long,
        jumlahTambah: Double,
        hargaBeliPerPcs: Long,
        stokMinimumBaru: Double? = null
    ): Menu = MenuDaoTxHelper.restockProdukJadi(
        dao = this,
        menuId = menuId,
        jumlahTambah = jumlahTambah,
        hargaBeliPerPcs = hargaBeliPerPcs,
        stokMinimumBaru = stokMinimumBaru
    )

    /**
     * Mencatat waste/barang rusak atau kedaluwarsa untuk Produk Jadi.
     */
    @Transaction
    suspend fun catatWasteProdukJadi(
        menuId: Long,
        jumlahRusak: Double,
        alasan: String
    ): LogWaste = MenuDaoTxHelper.catatWasteProdukJadi(
        dao = this,
        menuId = menuId,
        jumlahRusak = jumlahRusak,
        alasan = alasan
    )

    @Transaction
    suspend fun saveAddOnWithResep(
        addOnId: Long?,
        nama: String,
        hargaTambahan: Long,
        komposisi: List<Pair<Long, Double>>
    ): Long = MenuDaoTxHelper.saveAddOnWithResep(
        dao = this,
        addOnId = addOnId,
        nama = nama,
        hargaTambahan = hargaTambahan,
        komposisi = komposisi
    )

    @Transaction
    suspend fun stockOpnameMassalProdukJadi(entries: List<OpnameProdukEntry>): Int =
        MenuDaoTxHelper.stockOpnameMassalProdukJadi(
            dao = this,
            entries = entries
        )
}
