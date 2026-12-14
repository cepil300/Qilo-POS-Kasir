package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.LogStok
import com.example.data.local.entity.LogWaste
import kotlinx.coroutines.flow.Flow

data class OpnameBahanEntry(
    val bahanId: Long,
    val stokFisik: Double
)

@Dao
interface BahanBakuDao {

    @Query("SELECT * FROM bahan_baku ORDER BY nama ASC")
    fun getAllBahan(): Flow<List<BahanBaku>>

    @Query("SELECT * FROM bahan_baku ORDER BY id ASC")
    suspend fun getAllBahanOnce(): List<BahanBaku>

    @Query("SELECT * FROM bahan_baku WHERE id = :id")
    suspend fun getBahanById(id: Long): BahanBaku?

    @Query("SELECT * FROM bahan_baku WHERE LOWER(TRIM(nama)) = LOWER(TRIM(:nama)) LIMIT 1")
    suspend fun getBahanByNamaIgnoreCase(nama: String): BahanBaku?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBahan(bahan: BahanBaku): Long

    @Update
    suspend fun updateBahan(bahan: BahanBaku)

    @Query("UPDATE bahan_baku SET stok = :stokBaru, updatedAt = :updatedAt WHERE id = :bahanId")
    suspend fun updateStokAbsolute(
        bahanId: Long,
        stokBaru: Double,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Delete
    suspend fun deleteBahan(bahan: BahanBaku)

    @Query("DELETE FROM bahan_baku")
    suspend fun deleteAllBahan()

    @Insert
    suspend fun insertLogWaste(logWaste: LogWaste): Long

    @Delete
    suspend fun deleteLogWaste(logWaste: LogWaste)

    @Query("SELECT * FROM log_waste ORDER BY waktu DESC")
    fun getAllLogWaste(): Flow<List<LogWaste>>

    @Query("SELECT * FROM log_waste ORDER BY id ASC")
    suspend fun getAllLogWasteOnce(): List<LogWaste>

    @Query("SELECT * FROM log_waste WHERE waktu >= :startTime AND waktu <= :endTime ORDER BY waktu DESC")
    fun getLogWasteByPeriod(startTime: Long, endTime: Long): Flow<List<LogWaste>>

    @Insert
    suspend fun insertLogStok(logStok: LogStok): Long

    @Delete
    suspend fun deleteLogStok(logStok: LogStok)

    @Query("SELECT * FROM log_stok ORDER BY waktu DESC")
    fun getAllLogStok(): Flow<List<LogStok>>

    @Query("SELECT * FROM log_stok ORDER BY id ASC")
    suspend fun getAllLogStokOnce(): List<LogStok>

    @Query("SELECT * FROM log_stok WHERE waktu >= :sinceMillis ORDER BY id ASC")
    suspend fun getLogStokSinceOnce(sinceMillis: Long): List<LogStok>

    @Query("SELECT * FROM log_stok WHERE waktu >= :startTime AND waktu <= :endTime ORDER BY waktu DESC")
    fun getLogStokByPeriod(startTime: Long, endTime: Long): Flow<List<LogStok>>

    /**
     * Menyimpan bahan baku baru atau melakukan restock otomatis dengan Weighted Average Cost:
     * ((Sisa Stok Lama * Modal Lama) + Total Harga Beli Baru) / (Sisa Stok Lama + Jumlah Stok Baru)
     */
    @Transaction
    suspend fun tambahAtauRestockBahan(
        nama: String,
        satuan: String,
        jumlahStokBaru: Double,
        totalHargaBeliBaru: Double,
        batasMinimum: Double? = null,
        pakaiKemasan: Boolean = false,
        namaKemasan: String = "Kemasan",
        isiPerKemasan: Double = 1.0,
        qtyKemasan: Double? = null,
        catatan: String? = null,
        kategori: String = com.example.data.local.entity.BahanKategori.DEFAULT
    ): BahanBaku = BahanBakuDaoTxHelper.tambahAtauRestockBahan(
        dao = this,
        nama = nama,
        satuan = satuan,
        jumlahStokBaru = jumlahStokBaru,
        totalHargaBeliBaru = totalHargaBeliBaru,
        batasMinimum = batasMinimum,
        pakaiKemasan = pakaiKemasan,
        namaKemasan = namaKemasan,
        isiPerKemasan = isiPerKemasan,
        qtyKemasan = qtyKemasan,
        catatan = catatan,
        kategori = kategori
    )

    @Transaction
    suspend fun restockById(
        bahanId: Long,
        jumlahTambah: Double,
        totalHargaBeliBaru: Double,
        batasMinimum: Double? = null,
        pakaiKemasanInput: Boolean? = null,
        namaKemasanInput: String? = null,
        isiPerKemasanInput: Double? = null,
        qtyKemasan: Double? = null,
        catatan: String? = null
    ): BahanBaku = BahanBakuDaoTxHelper.restockById(
        dao = this,
        bahanId = bahanId,
        jumlahTambah = jumlahTambah,
        totalHargaBeliBaru = totalHargaBeliBaru,
        batasMinimum = batasMinimum,
        pakaiKemasanInput = pakaiKemasanInput,
        namaKemasanInput = namaKemasanInput,
        isiPerKemasanInput = isiPerKemasanInput,
        qtyKemasan = qtyKemasan,
        catatan = catatan
    )

    @Transaction
    suspend fun catatWasteBahan(
        bahanId: Long,
        jumlahRusak: Double,
        alasan: String
    ): LogWaste = BahanBakuDaoTxHelper.catatWasteBahan(
        dao = this,
        bahanId = bahanId,
        jumlahRusak = jumlahRusak,
        alasan = alasan
    )

    @Transaction
    suspend fun stockOpnameMassalBahan(entries: List<OpnameBahanEntry>): Int =
        BahanBakuDaoTxHelper.stockOpnameMassalBahan(
            dao = this,
            entries = entries
        )
}
