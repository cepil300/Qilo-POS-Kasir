package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.Kategori
import kotlinx.coroutines.flow.Flow

@Dao
interface KategoriDao {

    @Query("SELECT * FROM kategori ORDER BY urutan ASC, id ASC")
    fun getAllKategori(): Flow<List<Kategori>>

    @Query("SELECT * FROM kategori ORDER BY urutan ASC, id ASC")
    suspend fun getAllKategoriOnce(): List<Kategori>

    @Query("SELECT MAX(urutan) FROM kategori")
    suspend fun getMaxUrutan(): Int?

    @Query("SELECT COUNT(*) FROM menu WHERE LOWER(kategori) = LOWER(:namaKategori)")
    suspend fun countMenusByKategori(namaKategori: String): Int

    @Insert
    suspend fun insertKategori(kategori: Kategori): Long

    @Update
    suspend fun updateKategori(kategori: Kategori)

    @Delete
    suspend fun deleteKategori(kategori: Kategori)

    @Query("UPDATE menu SET kategori = :newName WHERE LOWER(kategori) = LOWER(:oldName)")
    suspend fun renameMenuKategori(oldName: String, newName: String)

    @Transaction
    suspend fun addKategori(nama: String): Long {
        val nextOrder = (getMaxUrutan() ?: -1) + 1
        return insertKategori(Kategori(nama = nama.trim(), urutan = nextOrder))
    }

    @Transaction
    suspend fun renameKategori(kategori: Kategori, newName: String) {
        val cleanNew = newName.trim()
        if (cleanNew.isBlank()) return
        val oldName = kategori.nama
        updateKategori(kategori.copy(nama = cleanNew))
        if (!oldName.equals(cleanNew, ignoreCase = false)) {
            renameMenuKategori(oldName, cleanNew)
        }
    }

    @Transaction
    suspend fun swapUrutan(first: Kategori, second: Kategori) {
        updateKategori(first.copy(urutan = second.urutan))
        updateKategori(second.copy(urutan = first.urutan))
    }
}
