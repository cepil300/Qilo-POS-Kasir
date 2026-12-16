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
        batasMinimum: Double?,
        pakaiKemasan: Boolean = false,
        namaKemasan: String = "Kemasan",
        isiPerKemasan: Double = 1.0,
        qtyKemasan: Double? = null,
        catatan: String? = null,
        kategori: String = com.example.data.local.entity.BahanKategori.DEFAULT
    ): BahanBaku {
        validateRestockInput(jumlahStokBaru, totalHargaBeliBaru)
        val cleanNama = nama.trim()
        val normalizedSatuan = com.example.data.local.entity.BahanSatuan.normalize(satuan)
        val existing = dao.getBahanByNamaIgnoreCase(cleanNama)
        val now = System.currentTimeMillis()
        val cleanNamaKemasan = namaKemasan.trim().ifBlank { "Kemasan" }
        val safeIsiPerKemasan = if (pakaiKemasan && isiPerKemasan > 0.0) isiPerKemasan else 1.0

        return if (existing == null) {
            val resolvedQtyKemasan = if (pakaiKemasan) {
                qtyKemasan?.takeIf { it > 0.0 } ?: (jumlahStokBaru / safeIsiPerKemasan)
            } else {
                null
            }
            val resolvedIsiLog = if (pakaiKemasan) safeIsiPerKemasan else null
            val resolvedCatatan = catatan?.trim()?.takeIf { it.isNotBlank() }
                ?: if (pakaiKemasan && resolvedQtyKemasan != null) {
                    "Input awal ${formatPackagingNumber(resolvedQtyKemasan)} $cleanNamaKemasan (@ ${formatPackagingNumber(safeIsiPerKemasan)} $normalizedSatuan)"
                } else {
                    "Input awal ${formatPackagingNumber(jumlahStokBaru)} $normalizedSatuan"
                }
            val newBahan = buildNewBahan(
                cleanNama = cleanNama,
                satuan = normalizedSatuan,
                jumlahStokBaru = jumlahStokBaru,
                totalHargaBeliBaru = totalHargaBeliBaru,
                batasMinimum = batasMinimum,
                pakaiKemasan = pakaiKemasan,
                namaKemasan = cleanNamaKemasan,
                isiPerKemasan = safeIsiPerKemasan,
                kategori = kategori,
                now = now
            )
            val id = dao.insertBahan(newBahan)
            dao.insertLogStok(
                buildInputStokLog(
                    id = id,
                    cleanNama = cleanNama,
                    satuan = normalizedSatuan,
                    jumlahStokBaru = jumlahStokBaru,
                    totalHargaBeliBaru = totalHargaBeliBaru,
                    qtyKemasan = resolvedQtyKemasan,
                    isiPerKemasan = resolvedIsiLog,
                    catatan = resolvedCatatan,
                    now = now
                )
            )
            newBahan.copy(id = id)
        } else {
            val plan = buildRestockPlan(
                existing = existing,
                jumlahTambah = jumlahStokBaru,
                totalHargaBeliBaru = totalHargaBeliBaru,
                batasMinimum = batasMinimum,
                pakaiKemasanInput = pakaiKemasan,
                namaKemasanInput = cleanNamaKemasan,
                isiPerKemasanInput = safeIsiPerKemasan,
                qtyKemasan = qtyKemasan,
                catatan = catatan,
                updateMasterPackagingConfig = pakaiKemasan,
                now = now
            )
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
        batasMinimum: Double?,
        pakaiKemasanInput: Boolean? = null,
        namaKemasanInput: String? = null,
        isiPerKemasanInput: Double? = null,
        qtyKemasan: Double? = null,
        catatan: String? = null
    ): BahanBaku {
        validateRestockByIdInput(jumlahTambah, totalHargaBeliBaru)
        val existing = dao.getBahanById(bahanId)
            ?: throw IllegalArgumentException("Bahan baku tidak ditemukan")
        val plan = buildRestockPlan(
            existing = existing,
            jumlahTambah = jumlahTambah,
            totalHargaBeliBaru = totalHargaBeliBaru,
            batasMinimum = batasMinimum,
            pakaiKemasanInput = pakaiKemasanInput,
            namaKemasanInput = namaKemasanInput,
            isiPerKemasanInput = isiPerKemasanInput,
            qtyKemasan = qtyKemasan,
            catatan = catatan,
            updateMasterPackagingConfig = (pakaiKemasanInput == true),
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
        pakaiKemasan: Boolean,
        namaKemasan: String,
        isiPerKemasan: Double,
        kategori: String,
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
            pakaiKemasan = pakaiKemasan,
            namaKemasan = namaKemasan.trim().ifBlank { "Kemasan" },
            isiPerKemasan = if (pakaiKemasan && isiPerKemasan > 0.0) isiPerKemasan else 1.0,
            kategori = com.example.data.local.entity.BahanKategori.normalize(kategori),
            updatedAt = now
        )
    }

    private fun buildInputStokLog(
        id: Long,
        cleanNama: String,
        satuan: String,
        jumlahStokBaru: Double,
        totalHargaBeliBaru: Double,
        qtyKemasan: Double?,
        isiPerKemasan: Double?,
        catatan: String,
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
        qtyKemasan = qtyKemasan,
        isiPerKemasan = isiPerKemasan,
        catatan = catatan,
        waktu = now
    )

    private fun buildRestockPlan(
        existing: BahanBaku,
        jumlahTambah: Double,
        totalHargaBeliBaru: Double,
        batasMinimum: Double?,
        pakaiKemasanInput: Boolean?,
        namaKemasanInput: String?,
        isiPerKemasanInput: Double?,
        qtyKemasan: Double?,
        catatan: String?,
        updateMasterPackagingConfig: Boolean,
        now: Long
    ): BahanSavePlan {
        val stokSebelum = existing.stok
        val totalStokBaru = stokSebelum + jumlahTambah
        val stokLamaEfektif = maxOf(0.0, stokSebelum)
        val totalBasisModal = stokLamaEfektif + jumlahTambah
        val weightedAverageCost = if (jumlahTambah > 0.0 && totalBasisModal > 0.0) {
            ((stokLamaEfektif * existing.hargaModalPerSatuan) + totalHargaBeliBaru) / totalBasisModal
        } else {
            existing.hargaModalPerSatuan
        }
        val batasMenipisBaru = (batasMinimum ?: existing.batasMinimum).coerceAtLeast(0.0)

        val usePkg = pakaiKemasanInput ?: existing.pakaiKemasan
        val resolvedNamaKemasan = (namaKemasanInput ?: existing.namaKemasan).trim().ifBlank { "Kemasan" }
        val resolvedIsi = if (usePkg) {
            (isiPerKemasanInput ?: existing.isiPerKemasan).takeIf { it > 0.0 } ?: 1.0
        } else {
            1.0
        }
        val logQtyKemasan = if (usePkg) {
            qtyKemasan?.takeIf { it > 0.0 } ?: (jumlahTambah / resolvedIsi)
        } else {
            null
        }
        val logIsiKemasan = if (usePkg) resolvedIsi else null
        val resolvedCatatan = catatan?.trim()?.takeIf { it.isNotBlank() }
            ?: if (usePkg && logQtyKemasan != null) {
                "Kulakan ${formatPackagingNumber(logQtyKemasan)} $resolvedNamaKemasan (@ ${formatPackagingNumber(resolvedIsi)} ${existing.satuan})"
            } else {
                "Kulakan ${formatPackagingNumber(jumlahTambah)} ${existing.satuan}"
            }

        val updated = existing.copy(
            stok = totalStokBaru,
            hargaModalPerSatuan = weightedAverageCost,
            batasMinimum = batasMenipisBaru,
            pakaiKemasan = if (updateMasterPackagingConfig && pakaiKemasanInput == true) true else existing.pakaiKemasan,
            namaKemasan = if (updateMasterPackagingConfig && pakaiKemasanInput == true) resolvedNamaKemasan else existing.namaKemasan,
            isiPerKemasan = if (updateMasterPackagingConfig && pakaiKemasanInput == true) resolvedIsi else existing.isiPerKemasan,
            updatedAt = now
        )
        val log = LogStok(
            itemId = existing.id,
            namaItem = existing.nama,
            satuan = existing.satuan,
            tipeAksi = "KULAKAN",
            kategoriItem = "Bahan Baku",
            jumlahTambah = jumlahTambah,
            stokSebelum = stokSebelum,
            stokSesudah = totalStokBaru,
            totalHargaBeli = totalHargaBeliBaru.roundToLong(),
            qtyKemasan = logQtyKemasan,
            isiPerKemasan = logIsiKemasan,
            catatan = resolvedCatatan,
            waktu = now
        )
        return BahanSavePlan(bahan = updated, logStok = log)
    }

    internal fun formatPackagingNumber(value: Double): String {
        return if (abs(value - value.roundToLong().toDouble()) < 1e-6) {
            value.roundToLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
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
