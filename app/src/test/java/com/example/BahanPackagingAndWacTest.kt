package com.example

import com.example.data.local.dao.BahanBakuDao
import com.example.data.local.dao.BahanBakuDaoTxHelper
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.LogStok
import com.example.data.local.entity.LogWaste
import com.example.data.remote.BahanBakuSyncDto
import com.example.data.remote.LogStokSyncDto
import com.example.data.remote.SupabaseManager.toSyncDto
import com.example.ui.viewmodel.BahanUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BahanPackagingAndWacTest {

    private class InMemoryBahanBakuDao : BahanBakuDao {
        private var nextBahanId = 1L
        private var nextLogId = 1L
        private var nextWasteId = 1L
        private val bahanList = mutableListOf<BahanBaku>()
        private val logList = mutableListOf<LogStok>()
        private val wasteList = mutableListOf<LogWaste>()
        private val bahanFlow = MutableStateFlow<List<BahanBaku>>(emptyList())
        private val logFlow = MutableStateFlow<List<LogStok>>(emptyList())
        private val wasteFlow = MutableStateFlow<List<LogWaste>>(emptyList())

        override fun getAllBahan(): Flow<List<BahanBaku>> = bahanFlow
        override suspend fun getAllBahanOnce(): List<BahanBaku> = bahanList.toList()
        override suspend fun getBahanById(id: Long): BahanBaku? = bahanList.find { it.id == id }
        override suspend fun getBahanByNamaIgnoreCase(nama: String): BahanBaku? =
            bahanList.find { it.nama.trim().equals(nama.trim(), ignoreCase = true) }

        override suspend fun insertBahan(bahan: BahanBaku): Long {
            val id = if (bahan.id > 0L) bahan.id else nextBahanId++
            val saved = bahan.copy(id = id)
            bahanList.add(saved)
            bahanFlow.value = bahanList.sortedBy { it.nama }
            return id
        }

        override suspend fun updateBahan(bahan: BahanBaku) {
            val idx = bahanList.indexOfFirst { it.id == bahan.id }
            if (idx >= 0) {
                bahanList[idx] = bahan
                bahanFlow.value = bahanList.sortedBy { it.nama }
            }
        }

        override suspend fun updateStokAbsolute(bahanId: Long, stokBaru: Double, updatedAt: Long) {
            val idx = bahanList.indexOfFirst { it.id == bahanId }
            if (idx >= 0) {
                bahanList[idx] = bahanList[idx].copy(stok = stokBaru, updatedAt = updatedAt)
                bahanFlow.value = bahanList.sortedBy { it.nama }
            }
        }

        override suspend fun deleteBahan(bahan: BahanBaku) {
            bahanList.removeAll { it.id == bahan.id }
            bahanFlow.value = bahanList.sortedBy { it.nama }
        }

        override suspend fun deleteAllBahan() {
            bahanList.clear()
            bahanFlow.value = emptyList()
        }

        override suspend fun insertLogWaste(logWaste: LogWaste): Long {
            val id = if (logWaste.id > 0L) logWaste.id else nextWasteId++
            wasteList.add(logWaste.copy(id = id))
            wasteFlow.value = wasteList.sortedByDescending { it.waktu }
            return id
        }

        override suspend fun deleteLogWaste(logWaste: LogWaste) {
            wasteList.removeAll { it.id == logWaste.id }
            wasteFlow.value = wasteList.sortedByDescending { it.waktu }
        }

        override fun getAllLogWaste(): Flow<List<LogWaste>> = wasteFlow
        override suspend fun getAllLogWasteOnce(): List<LogWaste> = wasteList.toList()
        override fun getLogWasteByPeriod(startTime: Long, endTime: Long): Flow<List<LogWaste>> =
            wasteFlow.map { list -> list.filter { it.waktu in startTime..endTime } }

        override suspend fun insertLogStok(logStok: LogStok): Long {
            val id = if (logStok.id > 0L) logStok.id else nextLogId++
            logList.add(logStok.copy(id = id))
            logFlow.value = logList.sortedByDescending { it.waktu }
            return id
        }

        override suspend fun deleteLogStok(logStok: LogStok) {
            logList.removeAll { it.id == logStok.id }
            logFlow.value = logList.sortedByDescending { it.waktu }
        }

        override fun getAllLogStok(): Flow<List<LogStok>> = logFlow
        override suspend fun getAllLogStokOnce(): List<LogStok> = logList.toList()
        override suspend fun getLogStokSinceOnce(sinceMillis: Long): List<LogStok> =
            logList.filter { it.waktu >= sinceMillis }

        override fun getLogStokByPeriod(startTime: Long, endTime: Long): Flow<List<LogStok>> =
            logFlow.map { list -> list.filter { it.waktu in startTime..endTime } }
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun packagingInputAndKulakanRestock_computeWacAndPreservePackagingMetadata() = runTest {
        val dao = InMemoryBahanBakuDao()

        // Input awal: Susu UHT 1 Botol @ 1000 ml = Rp 30.000 -> modal = Rp 30/ml
        val initial = BahanBakuDaoTxHelper.tambahAtauRestockBahan(
            dao = dao,
            nama = "Susu UHT",
            satuan = "ml",
            jumlahStokBaru = 1000.0,
            totalHargaBeliBaru = 30000.0,
            batasMinimum = 250.0,
            pakaiKemasan = true,
            namaKemasan = "Botol",
            isiPerKemasan = 1000.0,
            qtyKemasan = 1.0
        )
        assertTrue(initial.pakaiKemasan)
        assertEquals("Botol", initial.namaKemasan)
        assertEquals(1000.0, initial.isiPerKemasan, 0.001)
        assertEquals(1000.0, initial.stok, 0.001)
        assertEquals(30.0, initial.hargaModalPerSatuan, 0.001)

        // Kulakan restock: 2 Botol (@ 1000 ml = 2000 ml) total Rp 48.000
        // WAC = ((1000 * 30) + 48000) / (1000 + 2000) = 78000 / 3000 = 26.0/ml
        val restocked = BahanBakuDaoTxHelper.restockById(
            dao = dao,
            bahanId = initial.id,
            jumlahTambah = 2000.0,
            totalHargaBeliBaru = 48000.0,
            batasMinimum = null,
            pakaiKemasanInput = true,
            namaKemasanInput = "Botol",
            isiPerKemasanInput = 1000.0,
            qtyKemasan = 2.0
        )
        assertEquals(3000.0, restocked.stok, 0.001)
        assertEquals(26.0, restocked.hargaModalPerSatuan, 0.001)

        // Occasional curah/eceran restock: +500 ml Rp 20.000 while preserving master pakaiKemasan = true
        // WAC = ((3000 * 26) + 20000) / (3000 + 500) = 98000 / 3500 = 28.0/ml
        val curahRestock = BahanBakuDaoTxHelper.restockById(
            dao = dao,
            bahanId = initial.id,
            jumlahTambah = 500.0,
            totalHargaBeliBaru = 20000.0,
            batasMinimum = null,
            pakaiKemasanInput = false,
            namaKemasanInput = "Botol",
            isiPerKemasanInput = 1.0,
            qtyKemasan = null
        )
        assertTrue(curahRestock.pakaiKemasan)
        assertEquals(1000.0, curahRestock.isiPerKemasan, 0.001)
        assertEquals(3500.0, curahRestock.stok, 0.001)
        assertEquals(28.0, curahRestock.hargaModalPerSatuan, 0.001)

        val logs = dao.getAllLogStokOnce()
        assertEquals(3, logs.size)
        val inputLog = logs.first { it.tipeAksi == "INPUT_STOK" }
        assertEquals(1.0, inputLog.qtyKemasan!!, 0.001)
        assertEquals(1000.0, inputLog.isiPerKemasan!!, 0.001)
        assertEquals("Input awal 1 Botol (@ 1000 ml)", inputLog.catatan)

        val kulakanLog = logs.first { it.jumlahTambah == 2000.0 }
        assertEquals("KULAKAN", kulakanLog.tipeAksi)
        assertEquals(2.0, kulakanLog.qtyKemasan!!, 0.001)
        assertEquals(1000.0, kulakanLog.isiPerKemasan!!, 0.001)
        assertEquals("Kulakan 2 Botol (@ 1000 ml)", kulakanLog.catatan)

        val curahLog = logs.first { it.jumlahTambah == 500.0 }
        assertEquals("KULAKAN", curahLog.tipeAksi)
        assertNull(curahLog.qtyKemasan)
        assertNull(curahLog.isiPerKemasan)
        assertEquals("Kulakan 500 ml", curahLog.catatan)
    }

    @Test
    fun bulkInputAndNegativeStockWac_clampsStokLamaEfektifToZero() = runTest {
        val dao = InMemoryBahanBakuDao()

        // Bulk item (pakaiKemasan = false) resets isiPerKemasan to 1.0 and logs without qtyKemasan
        val gula = BahanBakuDaoTxHelper.tambahAtauRestockBahan(
            dao = dao,
            nama = "Gula Pasir",
            satuan = "gram",
            jumlahStokBaru = 1000.0,
            totalHargaBeliBaru = 16000.0,
            batasMinimum = 200.0,
            pakaiKemasan = false
        )
        assertFalse(gula.pakaiKemasan)
        assertEquals(1.0, gula.isiPerKemasan, 0.001)

        // Negative stock item: -200 ml @ modal Rp 25/ml, then restock 1 Jerigen (1000 ml) Rp 35.000
        val negativeId = dao.insertBahan(
            BahanBaku(
                nama = "Gula Aren Cair",
                satuan = "ml",
                stok = -200.0,
                hargaModalPerSatuan = 25.0,
                batasMinimum = 100.0,
                pakaiKemasan = true,
                namaKemasan = "Jerigen",
                isiPerKemasan = 1000.0
            )
        )
        val updated = BahanBakuDaoTxHelper.restockById(
            dao = dao,
            bahanId = negativeId,
            jumlahTambah = 1000.0,
            totalHargaBeliBaru = 35000.0,
            batasMinimum = null,
            pakaiKemasanInput = true,
            namaKemasanInput = "Jerigen",
            isiPerKemasanInput = 1000.0,
            qtyKemasan = 1.0
        )
        // stokLamaEfektif = maxOf(0.0, -200.0) = 0.0 -> WAC = 35000 / 1000 = 35.0
        assertEquals(800.0, updated.stok, 0.001)
        assertEquals(35.0, updated.hargaModalPerSatuan, 0.001)
    }

    @Test
    fun bahanUiState_computesPackagingAndWacPreviewAccurately() {
        val newPkgState = BahanUiState(
            namaInput = "Susu Oat",
            satuanInput = "ml",
            pakaiKemasanInput = true,
            namaKemasanInput = "Karton",
            isiPerKemasanInput = "1000",
            qtyKemasanInput = "2",
            totalHargaBeliInput = "76000",
            batasMinimumInput = "500"
        )
        assertEquals(2000.0, newPkgState.totalStokMasukParsed, 0.001)
        assertEquals(38.0, newPkgState.previewModalMasukPerSatuan, 0.001)
        assertEquals(2000.0, newPkgState.previewStokBaru, 0.001)
        assertEquals(38.0, newPkgState.previewModalBaru, 0.001)

        val existing = BahanBaku(
            id = 5L,
            nama = "Susu Oat",
            satuan = "ml",
            stok = 2000.0,
            hargaModalPerSatuan = 38.0,
            batasMinimum = 500.0,
            pakaiKemasan = true,
            namaKemasan = "Karton",
            isiPerKemasan = 1000.0
        )
        val restockPkgState = BahanUiState(
            namaInput = "Susu Oat",
            satuanInput = "ml",
            pakaiKemasanInput = true,
            namaKemasanInput = "Karton",
            isiPerKemasanInput = "1000",
            qtyKemasanInput = "1",
            totalHargaBeliInput = "44000",
            batasMinimumInput = "500",
            matchedExisting = existing
        )
        assertEquals(1000.0, restockPkgState.totalStokMasukParsed, 0.001)
        assertEquals(44.0, restockPkgState.previewModalMasukPerSatuan, 0.001)
        assertEquals(3000.0, restockPkgState.previewStokBaru, 0.001)
        // ((2000 * 38) + 44000) / 3000 = 120000 / 3000 = 40.0
        assertEquals(40.0, restockPkgState.previewModalBaru, 0.001)
    }

    @Test
    fun packagingRestock_keepsExistingIsiPerKemasanImmutableWhileCurahPreservesMasterConfig() = runTest {
        val dao = InMemoryBahanBakuDao()
        val existing = BahanBakuDaoTxHelper.tambahAtauRestockBahan(
            dao = dao,
            nama = "Sirup Hazelnut",
            satuan = "ml",
            jumlahStokBaru = 750.0,
            totalHargaBeliBaru = 60000.0,
            batasMinimum = 150.0,
            pakaiKemasan = true,
            namaKemasan = "Botol",
            isiPerKemasan = 750.0,
            qtyKemasan = 1.0
        )

        val restocked = BahanBakuDaoTxHelper.restockById(
            dao = dao,
            bahanId = existing.id,
            jumlahTambah = 1500.0,
            totalHargaBeliBaru = 114000.0,
            batasMinimum = null,
            pakaiKemasanInput = true,
            namaKemasanInput = existing.namaKemasan,
            isiPerKemasanInput = existing.isiPerKemasan,
            qtyKemasan = 2.0
        )
        assertEquals(750.0, restocked.isiPerKemasan, 0.001)
        assertEquals(2250.0, restocked.stok, 0.001)
    }

    @Test
    fun supabaseSyncDtos_serializePackagingAndDecodeLegacyNulls() {
        val localBahan = BahanBaku(
            id = 7L,
            nama = "Sirup Vanilla",
            satuan = "ml",
            stok = 1500.0,
            hargaModalPerSatuan = 45.0,
            batasMinimum = 300.0,
            pakaiKemasan = true,
            namaKemasan = "Botol",
            isiPerKemasan = 750.0,
            updatedAt = 1_796_200_000_000L
        )
        val dto = localBahan.toSyncDto(userId = "user-1", remoteId = "rem-7")
        val obj = json.encodeToJsonElement(dto).jsonObject
        assertEquals("true", obj["pakai_kemasan"]?.jsonPrimitive?.content)
        assertEquals("Botol", obj["nama_kemasan"]?.jsonPrimitive?.content)
        assertEquals("750.0", obj["isi_per_kemasan"]?.jsonPrimitive?.content)

        val legacyJson = """
            {
              "id": "rem-7",
              "user_id": "user-1",
              "local_id": 7,
              "nama": "Sirup Vanilla",
              "satuan": "ml",
              "stok": 2250.0,
              "harga_modal_satuan": 44,
              "batas_minimum": 300.0,
              "updated_at": 1796200500000
            }
        """.trimIndent()
        val legacyDto = json.decodeFromString<BahanBakuSyncDto>(legacyJson)
        assertNull(legacyDto.pakaiKemasan)
        assertNull(legacyDto.namaKemasan)
        assertNull(legacyDto.isiPerKemasan)

        val logDto = LogStok(
            id = 12L,
            itemId = 7L,
            namaItem = "Sirup Vanilla",
            satuan = "ml",
            tipeAksi = "KULAKAN",
            kategoriItem = "Bahan Baku",
            jumlahTambah = 1500.0,
            stokSebelum = 750.0,
            stokSesudah = 2250.0,
            totalHargaBeli = 90000L,
            qtyKemasan = 2.0,
            isiPerKemasan = 750.0,
            catatan = "Kulakan 2 Botol (@ 750 ml)",
            waktu = 1_796_200_100_000L
        ).toSyncDto(userId = "user-1", remoteId = "rem-log-12")
        val logObj = json.encodeToJsonElement(logDto).jsonObject
        assertEquals("KULAKAN", logObj["jenis_aktivitas"]?.jsonPrimitive?.content)
        assertEquals("2.0", logObj["qty_kemasan"]?.jsonPrimitive?.content)
        assertEquals("750.0", logObj["isi_per_kemasan"]?.jsonPrimitive?.content)
        assertEquals("Kulakan 2 Botol (@ 750 ml)", logObj["catatan"]?.jsonPrimitive?.content)

        val decodedLog = json.decodeFromString<LogStokSyncDto>(logObj.toString())
        assertEquals(2.0, decodedLog.qtyKemasan!!, 0.001)
        assertEquals(750.0, decodedLog.isiPerKemasan!!, 0.001)
    }
}
