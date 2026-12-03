package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.Karyawan
import kotlinx.coroutines.flow.Flow

@Dao
interface KaryawanDao {

    @Query("SELECT * FROM karyawan ORDER BY nama ASC")
    fun getAllKaryawan(): Flow<List<Karyawan>>

    @Query("SELECT * FROM karyawan ORDER BY id ASC")
    suspend fun getAllKaryawanOnce(): List<Karyawan>

    @Query("SELECT * FROM karyawan WHERE isActive = 1 ORDER BY nama ASC")
    fun getActiveKaryawan(): Flow<List<Karyawan>>

    @Query("SELECT * FROM karyawan WHERE id = :id LIMIT 1")
    suspend fun getKaryawanById(id: Long): Karyawan?

    @Query("SELECT * FROM karyawan WHERE LOWER(nama) = LOWER(:nama) LIMIT 1")
    suspend fun getKaryawanByNama(nama: String): Karyawan?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKaryawan(karyawan: Karyawan): Long

    @Update
    suspend fun updateKaryawan(karyawan: Karyawan)

    @Delete
    suspend fun deleteKaryawan(karyawan: Karyawan)

    @Query("DELETE FROM karyawan")
    suspend fun deleteAllKaryawan()
}
