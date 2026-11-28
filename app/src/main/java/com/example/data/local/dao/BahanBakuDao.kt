package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.LogWaste
import kotlinx.coroutines.flow.Flow
import kotlin.math.roundToLong

@Dao
interface BahanBakuDao {

    @Query("SELECT * FROM bahan_baku ORDER BY nama ASC")
    fun getAllBahan(): Flow<List<BahanBaku>>

    @Query("SELECT * FROM bahan_baku WHERE id = :id")
    suspend fun getBahanById(id: Long): BahanBaku?

    @Query("SELECT * FROM bahan_baku WHERE LOWER(TRIM(nama)) = LOWER(TRIM(:nama)) LIMIT 1")
    suspend fun getBahanByNamaIgnoreCase(nama: String): BahanBaku?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBahan(bahan: BahanBaku): Long

    @Update
    suspend fun updateBahan(bahan: BahanBaku)

    @Delete
    suspend fun deleteBahan(bahan: BahanBaku)

    @Insert
    suspend fun insertLogWaste(logWaste: LogWaste): Long

    @Query("SELECT * FROM log_waste ORDER BY waktu DESC")
    fun getAllLogWaste(): Flow<List<LogWaste>>

    @Query("SELECT * FROM log_waste WHERE waktu >= :startTime AND waktu <= :endTime ORDER BY waktu DESC")
    fun getLogWasteByPeriod(startTime: Long, endTime: Long): Flow<List<LogWaste>>

    /**
     * Menyimpan bahan baku baru atau melakukan restock otomatis dengan Weighted Average Cost:
     * ((Sisa Stok Lama * Modal Lama) + Total Harga Beli Baru) / (Sisa Stok Lama + Jumlah Stok Baru)
     */
    @Transaction
    suspend fun tambahAtauRestockBahan(
        nama: String,
        satuan: String,
        jumlahStokBaru: Double,
        totalHargaBeliBaru: Double
    ): BahanBaku {
        require(jumlahStokBaru > 0.0) { "Jumlah stok harus lebih dari 0" }
        require(totalHargaBeliBaru >= 0.0) { "Harga beli tidak valid" }

        val cleanNama = nama.trim()
        val existing = getBahanByNamaIgnoreCase(cleanNama)
        val now = System.currentTimeMillis()

        return if (existing == null) {
            val modalPerSatuan = totalHargaBeliBaru / jumlahStokBaru
            val newBahan = BahanBaku(
                nama = cleanNama,
                satuan = satuan,
                stok = jumlahStokBaru,
                hargaModalPerSatuan = modalPerSatuan,
                batasMinimum = if (satuan.equals("pcs", ignoreCase = true)) 15.0 else 150.0,
                updatedAt = now
            )
            val id = insertBahan(newBahan)
            newBahan.copy(id = id)
        } else {
            val stokLama = existing.stok.coerceAtLeast(0.0)
            val totalStokBaru = stokLama + jumlahStokBaru
            val weightedAverageCost = if (totalStokBaru > 0.0) {
                ((stokLama * existing.hargaModalPerSatuan) + totalHargaBeliBaru) / totalStokBaru
            } else {
                existing.hargaModalPerSatuan
            }
            val updated = existing.copy(
                stok = totalStokBaru,
                hargaModalPerSatuan = weightedAverageCost,
                updatedAt = now
            )
            updateBahan(updated)
            updated
        }
    }

    @Transaction
    suspend fun restockById(
        bahanId: Long,
        jumlahTambah: Double,
        totalHargaBeliBaru: Double
    ): BahanBaku {
        require(jumlahTambah > 0.0) { "Jumlah restock harus lebih dari 0" }
        require(totalHargaBeliBaru >= 0.0) { "Total harga beli tidak valid" }

        val existing = getBahanById(bahanId)
            ?: throw IllegalArgumentException("Bahan baku tidak ditemukan")

        val stokLama = existing.stok.coerceAtLeast(0.0)
        val totalStokBaru = stokLama + jumlahTambah
        val weightedAverageCost = ((stokLama * existing.hargaModalPerSatuan) + totalHargaBeliBaru) / totalStokBaru

        val updated = existing.copy(
            stok = totalStokBaru,
            hargaModalPerSatuan = weightedAverageCost,
            updatedAt = System.currentTimeMillis()
        )
        updateBahan(updated)
        return updated
    }

    @Transaction
    suspend fun catatWasteBahan(
        bahanId: Long,
        jumlahRusak: Double,
        alasan: String
    ): LogWaste {
        require(jumlahRusak > 0.0) { "Jumlah rusak harus lebih dari 0" }
        val existing = getBahanById(bahanId)
            ?: throw IllegalArgumentException("Bahan baku tidak ditemukan")
        require(jumlahRusak <= existing.stok) {
            "Jumlah waste (${jumlahRusak}) melebihi sisa stok (${existing.stok} ${existing.satuan})"
        }

        val updated = existing.copy(
            stok = (existing.stok - jumlahRusak).coerceAtLeast(0.0),
            updatedAt = System.currentTimeMillis()
        )
        updateBahan(updated)

        val kerugian = (jumlahRusak * existing.hargaModalPerSatuan).roundToLong()
        val log = LogWaste(
            bahanId = existing.id,
            namaBahan = existing.nama,
            satuan = existing.satuan,
            jumlahRusak = jumlahRusak,
            nilaiKerugianHpp = kerugian,
            alasan = alasan.ifBlank { "Rusak / Terbuang" },
            waktu = System.currentTimeMillis()
        )
        val logId = insertLogWaste(log)
        return log.copy(id = logId)
    }
}
