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
import com.example.data.local.entity.PotonganBahanItem
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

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

    @Transaction
    suspend fun voidTransaksi(
        transaksiId: Long,
        alasan: String,
        voidOleh: String,
        kembalikanStok: Boolean
    ): TransaksiWithDetails {
        val twd = getTransaksiWithDetailsById(transaksiId)
            ?: throw IllegalArgumentException("Transaksi tidak ditemukan")
        require(!twd.transaksi.isVoid) { "Transaksi ini sudah di-void sebelumnya" }

        val now = System.currentTimeMillis()
        if (kembalikanStok) {
            for (detail in twd.details) {
                val potongan = PotonganBahanItem.fromJson(detail.rincianPotongBahan)
                for (item in potongan) {
                    if (item.jumlahTerpotong <= 0.0) continue
                    if (item.bahanId < 0L) {
                        val menuId = -item.bahanId
                        val menu = findMenuById(menuId)
                        if (menu != null && menu.isProdukJadi) {
                            updateStokMenuLangsung(
                                menuId = menuId,
                                stokBaru = menu.stokLangsung + item.jumlahTerpotong
                            )
                        }
                    } else if (item.bahanId > 0L) {
                        val bahan = findBahanById(item.bahanId)
                        if (bahan != null) {
                            updateStokBahan(
                                bahanId = item.bahanId,
                                stokBaru = bahan.stok + item.jumlahTerpotong,
                                updatedAt = now
                            )
                        }
                    }
                }
            }
        }

        val cleanAlasan = alasan.trim().ifBlank { "Dibatalkan oleh Pemilik" }
        val cleanOleh = voidOleh.trim().ifBlank { "Pemilik" }
        markTransaksiVoid(
            id = transaksiId,
            alasan = cleanAlasan,
            waktu = now,
            voidOleh = cleanOleh
        )

        return getTransaksiWithDetailsById(transaksiId)
            ?: twd.copy(
                transaksi = twd.transaksi.copy(
                    isVoid = true,
                    alasanVoid = cleanAlasan,
                    waktuVoid = now,
                    voidOleh = cleanOleh
                )
            )
    }

    /**
     * Transaksi Checkout atomik:
     * 1. Hitung total kebutuhan bahan baku (menu racikan + add-on) dan stok langsung (produk jadi) * qty.
     * 2. Validasi sisa stok bahan baku & produk jadi; lempar InsufficientStockException jika kurang.
     * 3. Kurangi stok bahan baku dan stokLangsung produk jadi di database.
     * 4. Hitung HPP akurat, pajak, service charge, serta metode bayar (termasuk Split Tunai + QRIS).
     * 5. Hapus HoldOrder jika checkout berasal dari pesanan yang di-hold.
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
        nominalTunaiSplitInput: Long = 0L
    ): TransaksiWithDetails {
        require(items.isNotEmpty()) { "Keranjang belanja kosong" }

        // 1. Akumulasi kebutuhan produk jadi & seluruh bahan baku per item
        val menuSnapshotMap = mutableMapOf<Long, Menu>()
        val totalKebutuhanProdukJadi = mutableMapOf<Long, Double>()
        val totalKebutuhanBahan = mutableMapOf<Long, Double>()
        val itemKebutuhanList = mutableListOf<Map<Long, Double>>()

        for (line in items) {
            val menu = menuSnapshotMap[line.menuId] ?: findMenuById(line.menuId)?.also {
                menuSnapshotMap[line.menuId] = it
            }

            val perUnitKebutuhan = mutableMapOf<Long, Double>()
            if (menu != null && menu.isProdukJadi) {
                totalKebutuhanProdukJadi[menu.id] =
                    (totalKebutuhanProdukJadi[menu.id] ?: 0.0) + line.qty.toDouble()
            } else {
                for (resep in getResepMenuRaw(line.menuId)) {
                    perUnitKebutuhan[resep.bahanId] =
                        (perUnitKebutuhan[resep.bahanId] ?: 0.0) + resep.jumlahPakai
                }
            }

            for (addOnId in line.addOnIds) {
                for (resep in getResepAddOnRaw(addOnId)) {
                    perUnitKebutuhan[resep.bahanId] =
                        (perUnitKebutuhan[resep.bahanId] ?: 0.0) + resep.jumlahPakai
                }
            }

            val lineKebutuhan = mutableMapOf<Long, Double>()
            for ((bahanId, perUnitQty) in perUnitKebutuhan) {
                val totalLineQty = perUnitQty * line.qty
                lineKebutuhan[bahanId] = totalLineQty
                totalKebutuhanBahan[bahanId] = (totalKebutuhanBahan[bahanId] ?: 0.0) + totalLineQty
            }
            itemKebutuhanList.add(lineKebutuhan)
        }

        // 2a. Validasi stok Produk Jadi (tanpa racikan)
        for ((menuId, dibutuhkan) in totalKebutuhanProdukJadi) {
            val menu = menuSnapshotMap.getValue(menuId)
            if (menu.stokLangsung + 1e-6 < dibutuhkan) {
                val sisaFormatted = if (menu.stokLangsung % 1.0 == 0.0) {
                    menu.stokLangsung.toInt().toString()
                } else {
                    String.format(Locale.US, "%.1f", menu.stokLangsung)
                }
                val butuhFormatted = if (dibutuhkan % 1.0 == 0.0) {
                    dibutuhkan.toInt().toString()
                } else {
                    String.format(Locale.US, "%.1f", dibutuhkan)
                }
                throw InsufficientStockException(
                    "Stok ${menu.nama} tidak cukup! Butuh $butuhFormatted pcs, tersisa $sisaFormatted pcs."
                )
            }
        }

        // 2b. Validasi seluruh stok bahan baku di database
        val bahanSnapshotMap = mutableMapOf<Long, BahanBaku>()
        for ((bahanId, dibutuhkan) in totalKebutuhanBahan) {
            val bahan = findBahanById(bahanId)
                ?: throw InsufficientStockException("Bahan baku dengan ID $bahanId tidak ditemukan")
            if (bahan.stok + 1e-6 < dibutuhkan) {
                val sisaFormatted = if (bahan.stok % 1.0 == 0.0) bahan.stok.toInt().toString() else String.format(Locale.US, "%.1f", bahan.stok)
                val butuhFormatted = if (dibutuhkan % 1.0 == 0.0) dibutuhkan.toInt().toString() else String.format(Locale.US, "%.1f", dibutuhkan)
                throw InsufficientStockException(
                    "Stok ${bahan.nama} tidak cukup! Butuh $butuhFormatted ${bahan.satuan}, tersisa $sisaFormatted ${bahan.satuan}."
                )
            }
            bahanSnapshotMap[bahanId] = bahan
        }

        // 3a. Kurangi stok langsung Produk Jadi
        for ((menuId, dibutuhkan) in totalKebutuhanProdukJadi) {
            val menu = menuSnapshotMap.getValue(menuId)
            val stokBaru = (menu.stokLangsung - dibutuhkan).coerceAtLeast(0.0)
            updateStokMenuLangsung(menuId, stokBaru)
        }

        // 3b. Kurangi stok bahan baku
        val now = System.currentTimeMillis()
        for ((bahanId, dibutuhkan) in totalKebutuhanBahan) {
            val bahan = bahanSnapshotMap.getValue(bahanId)
            val stokBaru = (bahan.stok - dibutuhkan).coerceAtLeast(0.0)
            updateStokBahan(bahanId, stokBaru, now)
        }

        // 4. Hitung total penjualan, diskon, dan HPP
        var subtotal = 0L
        var totalHpp = 0L
        val detailEntities = mutableListOf<DetailTransaksi>()

        items.forEachIndexed { index, line ->
            val unitPrice = line.hargaMenu + line.hargaTambahanAddOn
            val lineSubtotal = unitPrice * line.qty
            subtotal += lineSubtotal

            val menu = menuSnapshotMap[line.menuId]
            val lineKebutuhan = itemKebutuhanList[index]
            val potonganList = mutableListOf<PotonganBahanItem>()
            var lineHpp = 0L

            if (menu != null && menu.isProdukJadi) {
                val hppProdukJadi = menu.hppLangsung.coerceAtLeast(0L) * line.qty
                lineHpp += hppProdukJadi
                potonganList.add(
                    PotonganBahanItem(
                        bahanId = -menu.id,
                        namaBahan = "${menu.nama} (Produk Jadi)",
                        satuan = "pcs",
                        jumlahTerpotong = line.qty.toDouble(),
                        nilaiHpp = hppProdukJadi
                    )
                )
            }

            for ((bahanId, qtyTerpotong) in lineKebutuhan) {
                val bahan = bahanSnapshotMap.getValue(bahanId)
                val hppBahan = (qtyTerpotong * bahan.hargaModalPerSatuan).roundToLong()
                lineHpp += hppBahan
                potonganList.add(
                    PotonganBahanItem(
                        bahanId = bahanId,
                        namaBahan = bahan.nama,
                        satuan = bahan.satuan,
                        jumlahTerpotong = qtyTerpotong,
                        nilaiHpp = hppBahan
                    )
                )
            }

            val hppPerUnit = if (line.qty > 0) (lineHpp.toDouble() / line.qty).roundToLong() else 0L
            totalHpp += lineHpp

            detailEntities.add(
                DetailTransaksi(
                    transaksiId = 0L, // diisi setelah insertTransaksi
                    menuId = line.menuId,
                    namaMenu = line.namaMenu,
                    qty = line.qty,
                    hargaSatuanMenu = line.hargaMenu,
                    addOnsSummary = line.addOnsSummary,
                    hargaTambahanAddOn = line.hargaTambahanAddOn,
                    catatan = line.catatan,
                    subtotalItem = lineSubtotal,
                    hppPerUnit = hppPerUnit,
                    totalHppItem = lineHpp,
                    rincianPotongBahan = PotonganBahanItem.toJson(potonganList)
                )
            )
        }

        val diskonRupiah = when (tipeDiskon) {
            "PERSEN" -> ((subtotal * nilaiDiskon.coerceIn(0L, 100L)) / 100.0).roundToLong()
            else -> nilaiDiskon.coerceIn(0L, subtotal)
        }
        val setelahDiskon = (subtotal - diskonRupiah).coerceAtLeast(0L)
        val cleanServicePersen = serviceChargePersen.coerceIn(0.0, 100.0)
        val cleanPajakPersen = pajakPersen.coerceIn(0.0, 100.0)
        val serviceChargeRupiah = ((setelahDiskon * cleanServicePersen) / 100.0).roundToLong()
        val pajakRupiah = (((setelahDiskon + serviceChargeRupiah) * cleanPajakPersen) / 100.0).roundToLong()
        val totalBayar = (setelahDiskon + serviceChargeRupiah + pajakRupiah).coerceAtLeast(0L)

        val nominalTunai: Long
        val nominalQris: Long
        val uangDiterima: Long
        val kembalian: Long

        when {
            metodePembayaran.equals("Tunai", ignoreCase = true) -> {
                require(uangDiterimaInput >= totalBayar) {
                    "Uang diterima kurang dari total bayar"
                }
                nominalTunai = totalBayar
                nominalQris = 0L
                uangDiterima = uangDiterimaInput
                kembalian = (uangDiterima - totalBayar).coerceAtLeast(0L)
            }
            metodePembayaran.equals("Tunai + QRIS", ignoreCase = true) -> {
                require(totalBayar >= 2L && nominalTunaiSplitInput in 1L until totalBayar) {
                    "Nominal Tunai split harus antara Rp 1 dan kurang dari total bayar"
                }
                nominalTunai = nominalTunaiSplitInput
                nominalQris = totalBayar - nominalTunaiSplitInput
                uangDiterima = totalBayar
                kembalian = 0L
            }
            else -> {
                nominalTunai = 0L
                nominalQris = totalBayar
                uangDiterima = totalBayar
                kembalian = 0L
            }
        }

        val datePart = SimpleDateFormat("yyMMdd", Locale.getDefault()).format(Date(now))
        val timePart = SimpleDateFormat("HHmmss", Locale.getDefault()).format(Date(now))
        val nomorStruk = "KK-$datePart-$timePart"

        val cleanTipePesanan = tipePesanan.trim().ifBlank { "Dine-In" }
        val cleanNomorMeja = if (cleanTipePesanan == "Dine-In") nomorMeja.trim() else ""

        val transaksi = Transaksi(
            nomorStruk = nomorStruk,
            waktuTransaksi = now,
            subtotal = subtotal,
            tipeDiskon = tipeDiskon,
            nilaiDiskon = nilaiDiskon,
            diskonRupiah = diskonRupiah,
            totalBayar = totalBayar,
            totalHpp = totalHpp,
            metodePembayaran = metodePembayaran,
            uangDiterima = uangDiterima,
            kembalian = kembalian,
            namaPelanggan = namaPelanggan.trim(),
            namaKasir = namaKasir.trim().ifBlank { "Pemilik" },
            tipePesanan = cleanTipePesanan,
            nomorMeja = cleanNomorMeja,
            pajakPersen = cleanPajakPersen,
            pajakRupiah = pajakRupiah,
            serviceChargePersen = cleanServicePersen,
            serviceChargeRupiah = serviceChargeRupiah,
            nominalTunai = nominalTunai,
            nominalQris = nominalQris
        )

        val transaksiId = insertTransaksi(transaksi)
        val savedDetails = detailEntities.map { it.copy(transaksiId = transaksiId) }
        insertDetails(savedDetails)

        if (holdOrderId != null) {
            deleteHoldOrderById(holdOrderId)
        }

        return getTransaksiWithDetailsById(transaksiId)
            ?: TransaksiWithDetails(transaksi.copy(id = transaksiId), savedDetails)
    }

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
        deleteAllDetailTransaksi()
        deleteAllTransaksi()
        deleteAllHoldOrders()
        deleteAllPengeluaranKas()
        deleteAllLogWaste()
        deleteAllLogStok()
    }
}

data class ResepBahanPair(
    val bahanId: Long,
    val jumlahPakai: Double
)
