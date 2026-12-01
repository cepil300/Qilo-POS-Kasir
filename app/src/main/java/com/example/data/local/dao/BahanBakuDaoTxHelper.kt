package com.example.data.local.dao

import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.LogStok
import com.example.data.local.entity.LogWaste
import kotlin.math.abs
import kotlin.math.roundToLong

private data class BahanSavePlan(
    val bahan: BahanBaku,
    val logStok: LogStok
)

private data class WasteBahanPlan(
    val updatedBahan: BahanBaku,
    val logWaste: LogWaste
)

internal object BahanBakuDaoTxHelper {

    suspend fun tambahAtauRestockBahan(
        dao: BahanBakuDao,
        nama: String,
        satuan: String,
        jumlahStokBaru: Double,
        totalHargaBeliBaru: Double,
        batasMinimum: Double?
    ): BahanBaku {
        validateRestockInput(jumlahStokBaru, totalHargaBeliBaru)
        val cleanNama = nama.trim()
        val existing = dao.getBahanByNamaIgnoreCase(cleanNama)
        val now = System.currentTimeMillis()

        return if (existing == null) {
            val newBahan = buildNewBahan(cleanNama, satuan, jumlahStokBaru, totalHargaBeliBaru, batasMinimum, now)
            val id = dao.insertBahan(newBahan)
            dao.insertLogStok(
                buildInputStokLog(id, cleanNama, satuan, jumlahStokBaru, totalHargaBeliBaru, now)
            )
            newBahan.copy(id = id)
        } else {
            val plan = buildRestockPlan(existing, jumlahStokBaru, totalHargaBeliBaru, batasMinimum, now)
            dao.updateBahan(plan.bahan)
            dao.insertLogStok(plan.logStok)
            plan.bahan
        }
    }

    suspend fun restockById(
        dao: BahanBakuDao,
        bahanId: Long,
        jumlahTambah: Double,
        totalHargaBeliBaru: Double,
        batasMinimum: Double?
    ): BahanBaku {
        validateRestockByIdInput(jumlahTambah, totalHargaBeliBaru)
        val existing = dao.getBahanById(bahanId)
            ?: throw IllegalArgumentException("Bahan baku tidak ditemukan")
        val plan = buildRestockPlan(
            existing = existing,
            jumlahTambah = jumlahTambah,
            totalHargaBeliBaru = totalHargaBeliBaru,
            batasMinimum = batasMinimum,
            now = System.currentTimeMillis()
        )
        dao.updateBahan(plan.bahan)
        dao.insertLogStok(plan.logStok)
        return plan.bahan
    }

    suspend fun catatWasteBahan(
        dao: BahanBakuDao,
        bahanId: Long,
        jumlahRusak: Double,
        alasan: String
    ): LogWaste {
        require(jumlahRusak > 0.0) { "Jumlah rusak harus lebih dari 0" }
        val existing = dao.getBahanById(bahanId)
            ?: throw IllegalArgumentException("Bahan baku tidak ditemukan")
        val plan = buildWasteBahanPlan(existing, jumlahRusak, alasan)
        dao.updateBahan(plan.updatedBahan)
        val logId = dao.insertLogWaste(plan.logWaste)
        return plan.logWaste.copy(id = logId)
    }

    suspend fun stockOpnameMassalBahan(
        dao: BahanBakuDao,
        entries: List<OpnameBahanEntry>
    ): Int {
        val now = System.currentTimeMillis()
        var updatedCount = 0
        for (entry in entries) {
            val existing = dao.getBahanById(entry.bahanId) ?: continue
            val plan = buildOpnamePlan(existing, entry.stokFisik, now) ?: continue
            dao.updateBahan(plan.bahan)
            dao.insertLogStok(plan.logStok)
            updatedCount++
        }
        return updatedCount
    }

    private fun validateRestockInput(jumlahStokBaru: Double, totalHargaBeliBaru: Double) {
        require(jumlahStokBaru > 0.0) { "Jumlah stok harus lebih dari 0" }
        require(totalHargaBeliBaru >= 0.0) { "Harga beli tidak valid" }
    }

    private fun validateRestockByIdInput(jumlahTambah: Double, totalHargaBeliBaru: Double) {
        require(jumlahTambah > 0.0) { "Jumlah restock harus lebih dari 0" }
        require(totalHargaBeliBaru >= 0.0) { "Total harga beli tidak valid" }
    }

    private fun buildNewBahan(
        cleanNama: String,
        satuan: String,
        jumlahStokBaru: Double,
        totalHargaBeliBaru: Double,
        batasMinimum: Double?,
        now: Long
    ): BahanBaku {
        val modalPerSatuan = totalHargaBeliBaru / jumlahStokBaru
        val batasMenipis = (batasMinimum ?: 0.0).coerceAtLeast(0.0)
        return BahanBaku(
            nama = cleanNama,
            satuan = satuan,
            stok = jumlahStokBaru,
            hargaModalPerSatuan = modalPerSatuan,
            batasMinimum = batasMenipis,
            updatedAt = now
        )
    }

    private fun buildInputStokLog(
        id: Long,
        cleanNama: String,
        satuan: String,
        jumlahStokBaru: Double,
        totalHargaBeliBaru: Double,
        now: Long
    ): LogStok = LogStok(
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

    private fun buildRestockPlan(
        existing: BahanBaku,
        jumlahTambah: Double,
        totalHargaBeliBaru: Double,
        batasMinimum: Double?,
        now: Long
    ): BahanSavePlan {
        val stokSebelum = existing.stok
        val totalStokBaru = stokSebelum + jumlahTambah
        val stokLamaPositif = stokSebelum.coerceAtLeast(0.0)
        val totalBasisModal = stokLamaPositif + jumlahTambah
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
        val log = LogStok(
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
        return BahanSavePlan(bahan = updated, logStok = log)
    }

    private fun buildWasteBahanPlan(
        existing: BahanBaku,
        jumlahRusak: Double,
        alasan: String
    ): WasteBahanPlan {
        require(jumlahRusak <= existing.stok) {
            "Jumlah waste (${jumlahRusak}) melebihi sisa stok (${existing.stok} ${existing.satuan})"
        }
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            stok = (existing.stok - jumlahRusak).coerceAtLeast(0.0),
            updatedAt = now
        )
        val kerugian = (jumlahRusak * existing.hargaModalPerSatuan).roundToLong()
        val log = LogWaste(
            bahanId = existing.id,
            namaBahan = existing.nama,
            satuan = existing.satuan,
            jumlahRusak = jumlahRusak,
            nilaiKerugianHpp = kerugian,
            alasan = alasan.ifBlank { "Rusak / Terbuang" },
            waktu = now
        )
        return WasteBahanPlan(updatedBahan = updated, logWaste = log)
    }

    private fun buildOpnamePlan(
        existing: BahanBaku,
        stokFisik: Double,
        now: Long
    ): BahanSavePlan? {
        val stokLama = existing.stok
        val delta = stokFisik - stokLama
        if (abs(delta) <= 1e-6) return null
        val updated = existing.copy(stok = stokFisik, updatedAt = now)
        val log = LogStok(
            itemId = existing.id,
            namaItem = existing.nama,
            satuan = existing.satuan,
            tipeAksi = "OPNAME",
            kategoriItem = "Bahan Baku",
            jumlahTambah = delta,
            stokSebelum = stokLama,
            stokSesudah = stokFisik,
            totalHargaBeli = 0L,
            waktu = now
        )
        return BahanSavePlan(bahan = updated, logStok = log)
    }
}
