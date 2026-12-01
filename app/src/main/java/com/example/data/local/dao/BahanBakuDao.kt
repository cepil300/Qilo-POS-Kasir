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
import kotlin.math.abs
import kotlin.math.roundToLong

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

    @Insert
    suspend fun insertLogWaste(logWaste: LogWaste): Long

    @Query("SELECT * FROM log_waste ORDER BY waktu DESC")
    fun getAllLogWaste(): Flow<List<LogWaste>>

    @Query("SELECT * FROM log_waste ORDER BY id ASC")
    suspend fun getAllLogWasteOnce(): List<LogWaste>

    @Query("SELECT * FROM log_waste WHERE waktu >= :startTime AND waktu <= :endTime ORDER BY waktu DESC")
    fun getLogWasteByPeriod(startTime: Long, endTime: Long): Flow<List<LogWaste>>

    @Insert
    suspend fun insertLogStok(logStok: LogStok): Long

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
        batasMinimum: Double? = null
    ): BahanBaku {
        require(jumlahStokBaru > 0.0) { "Jumlah stok harus lebih dari 0" }
        require(totalHargaBeliBaru >= 0.0) { "Harga beli tidak valid" }

        val cleanNama = nama.trim()
        val existing = getBahanByNamaIgnoreCase(cleanNama)
        val now = System.currentTimeMillis()

        return if (existing == null) {
            val modalPerSatuan = totalHargaBeliBaru / jumlahStokBaru
            val batasMenipis = (batasMinimum ?: 0.0).coerceAtLeast(0.0)
            val newBahan = BahanBaku(
                nama = cleanNama,
                satuan = satuan,
                stok = jumlahStokBaru,
                hargaModalPerSatuan = modalPerSatuan,
                batasMinimum = batasMenipis,
                updatedAt = now
            )
            val id = insertBahan(newBahan)
            insertLogStok(
                LogStok(
                    itemId = id,
                    namaItem = cleanNama,
                    satuan = satuan,
                    tipeAksi = "INPUT_STOK",
                    kategoriItem = "Bahan Baku",
                    jumlahTambah = jumlahStokBaru,
                    stokSebelum = 0.0,
                    stokSesudah = jumlahStokBaru,
                    totalHargaBeli = totalHargaBeliBaru.roundToLong(),
                    waktu = now
                )
            )
            newBahan.copy(id = id)
        } else {
            val stokSebelum = existing.stok
            val totalStokBaru = stokSebelum + jumlahStokBaru
            val stokLamaPositif = stokSebelum.coerceAtLeast(0.0)
            val totalBasisModal = stokLamaPositif + jumlahStokBaru
            val weightedAverageCost = if (totalBasisModal > 0.0) {
                ((stokLamaPositif * existing.hargaModalPerSatuan) + totalHargaBeliBaru) / totalBasisModal
            } else {
                existing.hargaModalPerSatuan
            }
            val batasMenipisBaru = (batasMinimum ?: existing.batasMinimum).coerceAtLeast(0.0)
            val updated = existing.copy(
                stok = totalStokBaru,
                hargaModalPerSatuan = weightedAverageCost,
                batasMinimum = batasMenipisBaru,
                updatedAt = now
            )
            updateBahan(updated)
            insertLogStok(
                LogStok(
                    itemId = existing.id,
                    namaItem = existing.nama,
                    satuan = existing.satuan,
                    tipeAksi = "RESTOCK",
                    kategoriItem = "Bahan Baku",
                    jumlahTambah = jumlahStokBaru,
                    stokSebelum = stokSebelum,
                    stokSesudah = totalStokBaru,
                    totalHargaBeli = totalHargaBeliBaru.roundToLong(),
                    waktu = now
                )
            )
            updated
        }
    }

    @Transaction
    suspend fun restockById(
        bahanId: Long,
        jumlahTambah: Double,
        totalHargaBeliBaru: Double,
        batasMinimum: Double? = null
    ): BahanBaku {
        require(jumlahTambah > 0.0) { "Jumlah restock harus lebih dari 0" }
        require(totalHargaBeliBaru >= 0.0) { "Total harga beli tidak valid" }

        val existing = getBahanById(bahanId)
            ?: throw IllegalArgumentException("Bahan baku tidak ditemukan")

        val now = System.currentTimeMillis()
        val stokSebelum = existing.stok
        val totalStokBaru = stokSebelum + jumlahTambah
        val stokLamaPositif = stokSebelum.coerceAtLeast(0.0)
        val totalBasisModal = stokLamaPositif + jumlahTambah
        val weightedAverageCost = ((stokLamaPositif * existing.hargaModalPerSatuan) + totalHargaBeliBaru) / totalBasisModal
        val batasMenipisBaru = (batasMinimum ?: existing.batasMinimum).coerceAtLeast(0.0)

        val updated = existing.copy(
            stok = totalStokBaru,
            hargaModalPerSatuan = weightedAverageCost,
            batasMinimum = batasMenipisBaru,
            updatedAt = now
        )
        updateBahan(updated)
        insertLogStok(
            LogStok(
                itemId = existing.id,
                namaItem = existing.nama,
                satuan = existing.satuan,
                tipeAksi = "RESTOCK",
                kategoriItem = "Bahan Baku",
                jumlahTambah = jumlahTambah,
                stokSebelum = stokSebelum,
                stokSesudah = totalStokBaru,
                totalHargaBeli = totalHargaBeliBaru.roundToLong(),
                waktu = now
            )
        )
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

    @Transaction
    suspend fun stockOpnameMassalBahan(entries: List<OpnameBahanEntry>): Int {
        val now = System.currentTimeMillis()
        var updatedCount = 0
        for (entry in entries) {
            val existing = getBahanById(entry.bahanId) ?: continue
            val stokBaru = entry.stokFisik
            val stokLama = existing.stok
            val delta = stokBaru - stokLama
            if (abs(delta) <= 1e-6) continue

            updateBahan(
                existing.copy(
                    stok = stokBaru,
                    updatedAt = now
                )
            )
            insertLogStok(
                LogStok(
                    itemId = existing.id,
                    namaItem = existing.nama,
                    satuan = existing.satuan,
                    tipeAksi = "OPNAME",
                    kategoriItem = "Bahan Baku",
                    jumlahTambah = delta,
                    stokSebelum = stokLama,
                    stokSesudah = stokBaru,
                    totalHargaBeli = 0L,
                    waktu = now
                )
            )
            updatedCount++
        }
        return updatedCount
    }
}
