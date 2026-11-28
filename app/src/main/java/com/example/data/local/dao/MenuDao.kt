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
import com.example.data.local.entity.Menu
import com.example.data.local.entity.MenuAddOnCrossRef
import com.example.data.local.entity.MenuWithResep
import com.example.data.local.entity.ResepAddOn
import com.example.data.local.entity.ResepMenu
import kotlinx.coroutines.flow.Flow

@Dao
interface MenuDao {

    @Transaction
    @Query("SELECT * FROM menu WHERE isActive = 1 ORDER BY kategori ASC, nama ASC")
    fun getAllMenuWithResep(): Flow<List<MenuWithResep>>

    @Transaction
    @Query("SELECT * FROM menu WHERE id = :menuId")
    suspend fun getMenuWithResepById(menuId: Long): MenuWithResep?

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
        allowedAddOnIds: List<Long> = emptyList()
    ): Long {
        val targetId = if (menuId == null || menuId == 0L) {
            insertMenu(
                Menu(
                    nama = nama.trim(),
                    kategori = kategori,
                    hargaJual = hargaJual,
                    hasAddOn = hasAddOn
                )
            )
        } else {
            updateMenu(
                Menu(
                    id = menuId,
                    nama = nama.trim(),
                    kategori = kategori,
                    hargaJual = hargaJual,
                    hasAddOn = hasAddOn
                )
            )
            deleteResepMenuByMenuId(menuId)
            deleteMenuAddOnRefsByMenuId(menuId)
            menuId
        }
        if (komposisi.isNotEmpty()) {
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
