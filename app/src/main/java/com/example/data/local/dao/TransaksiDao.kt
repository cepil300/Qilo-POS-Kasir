package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.DetailTransaksi
import com.example.data.local.entity.HoldOrder
import com.example.data.local.entity.Menu
import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.ShiftKasir
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import kotlinx.coroutines.flow.Flow

class InsufficientStockException(message: String) : Exception(message)

data class CheckoutLineRequest(
    val menuId: Long,
    val namaMenu: String,
    val hargaMenu: Long,
    val addOnIds: List<Long>,
    val addOnsSummary: String,
    val hargaTambahanAddOn: Long,
    val catatan: String,
    val qty: Int
)

@Dao
interface TransaksiDao {

    @Transaction
    @Query("SELECT * FROM transaksi ORDER BY waktuTransaksi DESC")
    fun getAllTransaksiWithDetails(): Flow<List<TransaksiWithDetails>>

    @Transaction
    @Query("SELECT * FROM transaksi ORDER BY waktuTransaksi DESC")
    suspend fun getAllTransaksiWithDetailsOnce(): List<TransaksiWithDetails>

    @Query("SELECT * FROM transaksi WHERE isSynced = 0 ORDER BY waktuTransaksi ASC")
    suspend fun getUnsyncedTransaksiOnce(): List<Transaksi>

    @Transaction
    @Query("SELECT * FROM transaksi WHERE isSynced = 0 ORDER BY waktuTransaksi ASC")
    suspend fun getUnsyncedTransaksiWithDetailsOnce(): List<TransaksiWithDetails>

    @Query("SELECT * FROM transaksi WHERE nomorStruk = :nomorStruk LIMIT 1")
    suspend fun getTransaksiByNomorStruk(nomorStruk: String): Transaksi?

    @Query("SELECT * FROM transaksi WHERE cloudId = :cloudId LIMIT 1")
    suspend fun getTransaksiByCloudId(cloudId: String): Transaksi?

    @Query("UPDATE transaksi SET isSynced = 1 WHERE id IN (:ids)")
    suspend fun markTransaksiSynced(ids: List<Long>)

    @Transaction
    @Query("SELECT * FROM transaksi WHERE waktuTransaksi >= :startTime AND waktuTransaksi <= :endTime ORDER BY waktuTransaksi DESC")
    fun getTransaksiByPeriod(startTime: Long, endTime: Long): Flow<List<TransaksiWithDetails>>

    @Transaction
    @Query("SELECT * FROM transaksi WHERE id = :id")
    suspend fun getTransaksiWithDetailsById(id: Long): TransaksiWithDetails?

    @Query("SELECT COUNT(*) FROM transaksi WHERE waktuTransaksi >= :dayStart AND waktuTransaksi <= :dayEnd")
    suspend fun getTodayTransactionCount(dayStart: Long, dayEnd: Long): Int

    @Insert
    suspend fun insertTransaksi(transaksi: Transaksi): Long

    @Update
    suspend fun updateTransaksi(transaksi: Transaksi)

    @Delete
    suspend fun deleteTransaksi(transaksi: Transaksi)

    @Query("DELETE FROM detail_transaksi WHERE transaksiId = :transaksiId")
    suspend fun deleteDetailsByTransaksiId(transaksiId: Long)

    @Transaction
    suspend fun deleteTransaksiWithDetails(transaksi: Transaksi) {
        deleteDetailsByTransaksiId(transaksi.id)
        deleteTransaksi(transaksi)
    }

    @Insert
    suspend fun insertDetails(details: List<DetailTransaksi>)

    // Hold Order
    @Query("SELECT * FROM hold_order ORDER BY waktuHold DESC")
    fun getAllHoldOrders(): Flow<List<HoldOrder>>

    @Query("SELECT * FROM hold_order ORDER BY id ASC")
    suspend fun getAllHoldOrdersOnce(): List<HoldOrder>

    @Query("SELECT * FROM hold_order WHERE id = :id LIMIT 1")
    suspend fun getHoldOrderById(id: Long): HoldOrder?

    @Insert
    suspend fun insertHoldOrder(holdOrder: HoldOrder): Long

    @Update
    suspend fun updateHoldOrder(holdOrder: HoldOrder)

    @Delete
    suspend fun deleteHoldOrder(holdOrder: HoldOrder)

    @Query("DELETE FROM hold_order WHERE id = :id")
    suspend fun deleteHoldOrderById(id: Long)

    // Kas Kecil
    @Query("SELECT * FROM pengeluaran_kas ORDER BY waktu DESC")
    fun getAllPengeluaranKas(): Flow<List<PengeluaranKas>>

    @Query("SELECT * FROM pengeluaran_kas ORDER BY id ASC")
    suspend fun getAllPengeluaranKasOnce(): List<PengeluaranKas>

    @Query("SELECT * FROM pengeluaran_kas WHERE waktu >= :startTime AND waktu <= :endTime ORDER BY waktu DESC")
    fun getPengeluaranKasByPeriod(startTime: Long, endTime: Long): Flow<List<PengeluaranKas>>

    @Insert
    suspend fun insertPengeluaranKas(pengeluaran: PengeluaranKas): Long

    @Delete
    suspend fun deletePengeluaranKas(pengeluaran: PengeluaranKas)

    // Internal helpers for Checkout Transaction
    @Query("SELECT * FROM menu WHERE id = :menuId")
    suspend fun findMenuById(menuId: Long): Menu?

    @Query("UPDATE menu SET stokLangsung = :stokBaru, updatedAt = :updatedAt WHERE id = :menuId")
    suspend fun updateStokMenuLangsung(menuId: Long, stokBaru: Double, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT * FROM bahan_baku WHERE id = :bahanId")
    suspend fun findBahanById(bahanId: Long): BahanBaku?

    @Query("UPDATE bahan_baku SET stok = :stokBaru, updatedAt = :updatedAt WHERE id = :bahanId")
    suspend fun updateStokBahan(bahanId: Long, stokBaru: Double, updatedAt: Long)

    @Query("SELECT bahanId, jumlahPakai FROM resep_menu WHERE menuId = :menuId")
    suspend fun getResepMenuRaw(menuId: Long): List<ResepBahanPair>

    @Query("SELECT bahanId, jumlahPakai FROM resep_add_on WHERE addOnId = :addOnId")
    suspend fun getResepAddOnRaw(addOnId: Long): List<ResepBahanPair>

    @Transaction
    @Query("SELECT * FROM transaksi WHERE waktuTransaksi >= :sinceMillis ORDER BY waktuTransaksi DESC")
    suspend fun getTransaksiSinceOnce(sinceMillis: Long): List<TransaksiWithDetails>

    @Query("SELECT * FROM pengeluaran_kas WHERE waktu >= :sinceMillis ORDER BY waktu DESC")
    suspend fun getPengeluaranSinceOnce(sinceMillis: Long): List<PengeluaranKas>

    @Query("UPDATE transaksi SET isVoid = 1, alasanVoid = :alasan, waktuVoid = :waktu, voidOleh = :voidOleh, isSynced = 0 WHERE id = :id")
    suspend fun markTransaksiVoid(id: Long, alasan: String, waktu: Long, voidOleh: String)

    @Query("SELECT * FROM shift_kasir WHERE status = 'BUKA' AND (:deviceId = '' OR deviceId = :deviceId OR deviceId = '') ORDER BY waktuBuka DESC LIMIT 1")
    suspend fun findActiveShiftForTx(deviceId: String): ShiftKasir?

    @Query("""
        UPDATE shift_kasir
        SET totalPenjualanTunai = :penjualanTunai,
            totalPenjualanQris = :penjualanQris,
            totalKasKecilCash = :kasKecilCash,
            uangDiharapkan = :uangDiharapkan,
            jumlahTransaksi = :jumlahTransaksi,
            deviceId = :resolvedDeviceId,
            updatedAt = :updatedAt
        WHERE id = :shiftId
    """)
    suspend fun updateShiftTotalsInTx(
        shiftId: Long,
        penjualanTunai: Long,
        penjualanQris: Long,
        kasKecilCash: Long,
        uangDiharapkan: Long,
        jumlahTransaksi: Int,
        resolvedDeviceId: String,
        updatedAt: Long
    )

    @Transaction
    suspend fun voidTransaksi(
        transaksiId: Long,
        alasan: String,
        voidOleh: String,
        kembalikanStok: Boolean,
        activeShiftDeviceId: String = ""
    ): TransaksiWithDetails = TransaksiDaoTxHelper.voidTransaksi(
        dao = this,
        transaksiId = transaksiId,
        alasan = alasan,
        voidOleh = voidOleh,
        kembalikanStok = kembalikanStok,
        activeShiftDeviceId = activeShiftDeviceId
    )

    /**
     * Transaksi Checkout atomik:
     * 1. Hitung total kebutuhan bahan baku (menu racikan + add-on) dan stok langsung (produk jadi) * qty.
     * 2. Validasi sisa stok bahan baku & produk jadi; lempar InsufficientStockException jika kurang.
     * 3. Kurangi stok bahan baku dan stokLangsung produk jadi di database.
     * 4. Hitung HPP akurat, pajak, service charge, serta metode bayar (termasuk Split Tunai + QRIS).
     * 5. Hapus HoldOrder jika checkout berasal dari pesanan yang di-hold.
     * 6. Perbarui saldo shift_kasir aktif dalam satu transaksi database.
     */
    @Transaction
    suspend fun prosesCheckout(
        items: List<CheckoutLineRequest>,
        tipeDiskon: String,
        nilaiDiskon: Long,
        metodePembayaran: String,
        uangDiterimaInput: Long,
        namaPelanggan: String,
        holdOrderId: Long?,
        namaKasir: String = "Pemilik",
        tipePesanan: String = "Dine-In",
        nomorMeja: String = "",
        pajakPersen: Double = 0.0,
        serviceChargePersen: Double = 0.0,
        nominalTunaiSplitInput: Long = 0L,
        activeShiftDeviceId: String = "",
        nomorStrukOverride: String? = null,
        keteranganDiskon: String = "",
        cashRoundingStep: Int = 0,
        cashRoundingMode: String = "NEAREST"
    ): TransaksiWithDetails = TransaksiDaoTxHelper.prosesCheckout(
        dao = this,
        params = CheckoutParams(
            items = items,
            tipeDiskon = tipeDiskon,
            nilaiDiskon = nilaiDiskon,
            metodePembayaran = metodePembayaran,
            uangDiterimaInput = uangDiterimaInput,
            namaPelanggan = namaPelanggan,
            holdOrderId = holdOrderId,
            namaKasir = namaKasir,
            tipePesanan = tipePesanan,
            nomorMeja = nomorMeja,
            pajakPersen = pajakPersen,
            serviceChargePersen = serviceChargePersen,
            nominalTunaiSplitInput = nominalTunaiSplitInput,
            activeShiftDeviceId = activeShiftDeviceId,
            nomorStrukOverride = nomorStrukOverride,
            keteranganDiskon = keteranganDiskon,
            cashRoundingStep = cashRoundingStep,
            cashRoundingMode = cashRoundingMode
        )
    )

    @Query("DELETE FROM detail_transaksi")
    suspend fun deleteAllDetailTransaksi()

    @Query("DELETE FROM transaksi")
    suspend fun deleteAllTransaksi()

    @Query("DELETE FROM hold_order")
    suspend fun deleteAllHoldOrders()

    @Query("DELETE FROM pengeluaran_kas")
    suspend fun deleteAllPengeluaranKas()

    @Query("DELETE FROM log_waste")
    suspend fun deleteAllLogWaste()

    @Query("DELETE FROM log_stok")
    suspend fun deleteAllLogStok()

    @Transaction
    suspend fun clearAllTransaksiData() {
        TransaksiDaoTxHelper.clearAllTransaksiData(this)
    }
}

data class ResepBahanPair(
    val bahanId: Long,
    val jumlahPakai: Double
)
