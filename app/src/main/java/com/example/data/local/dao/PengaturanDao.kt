package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.PengaturanToko
import kotlinx.coroutines.flow.Flow

@Dao
interface PengaturanDao {

    @Query("SELECT * FROM pengaturan_toko WHERE id = 1")
    fun observePengaturan(): Flow<PengaturanToko?>

    @Query("SELECT * FROM pengaturan_toko WHERE id = 1")
    suspend fun getPengaturanOnce(): PengaturanToko?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPengaturan(pengaturan: PengaturanToko)
}
