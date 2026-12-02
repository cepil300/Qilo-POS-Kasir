package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.ShiftKasir
import kotlinx.coroutines.flow.Flow

@Dao
interface ShiftDao {

    @Query("SELECT * FROM shift_kasir WHERE status = 'BUKA' AND (deviceId = :deviceId OR deviceId = '') ORDER BY waktuBuka DESC LIMIT 1")
    fun observeActiveShift(deviceId: String): Flow<ShiftKasir?>

    @Query("SELECT * FROM shift_kasir WHERE status = 'BUKA' AND (deviceId = :deviceId OR deviceId = '') ORDER BY waktuBuka DESC LIMIT 1")
    suspend fun getActiveShiftOnce(deviceId: String): ShiftKasir?

    @Query("SELECT * FROM shift_kasir WHERE status = 'BUKA' ORDER BY waktuBuka DESC LIMIT 1")
    fun observeActiveShift(): Flow<ShiftKasir?>

    @Query("SELECT * FROM shift_kasir WHERE status = 'BUKA' ORDER BY waktuBuka DESC LIMIT 1")
    suspend fun getActiveShiftOnce(): ShiftKasir?

    @Query("SELECT * FROM shift_kasir ORDER BY waktuBuka DESC")
    fun getAllShifts(): Flow<List<ShiftKasir>>

    @Query("SELECT * FROM shift_kasir ORDER BY id ASC")
    suspend fun getAllShiftsOnce(): List<ShiftKasir>

    @Query("SELECT * FROM shift_kasir WHERE status = 'TUTUP' ORDER BY waktuTutup DESC LIMIT :limit")
    fun getRecentClosedShifts(limit: Int = 20): Flow<List<ShiftKasir>>

    @Insert
    suspend fun insertShift(shift: ShiftKasir): Long

    @Update
    suspend fun updateShift(shift: ShiftKasir)

    @Delete
    suspend fun deleteShift(shift: ShiftKasir)

    @Query("DELETE FROM shift_kasir")
    suspend fun deleteAllShifts()
}
