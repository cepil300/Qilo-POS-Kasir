package com.example.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "transaksi")
data class Transaksi(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nomorStruk: String,
    val waktuTransaksi: Long = System.currentTimeMillis(),
    val subtotal: Long,
    val tipeDiskon: String, // "NOMINAL" atau "PERSEN"
    val nilaiDiskon: Long,
    val diskonRupiah: Long,
    val totalBayar: Long,
    val totalHpp: Long,
    val metodePembayaran: String, // "Tunai", "QRIS / Transfer", atau "Tunai + QRIS"
    val uangDiterima: Long,
    val kembalian: Long,
    val namaPelanggan: String = "",
    val namaKasir: String = "Pemilik",
    val tipePesanan: String = "Dine-In",
    val nomorMeja: String = "",
    val pajakPersen: Double = 0.0,
    val pajakRupiah: Long = 0L,
    val serviceChargePersen: Double = 0.0,
    val serviceChargeRupiah: Long = 0L,
    val nominalTunai: Long = 0L,
    val nominalQris: Long = 0L,
    val isVoid: Boolean = false,
    val alasanVoid: String = "",
    val waktuVoid: Long = 0L,
    val voidOleh: String = "",
    val isSynced: Boolean = false
)

fun Transaksi.effectiveTunai(): Long = when {
    isVoid -> 0L
    nominalTunai > 0L || nominalQris > 0L -> nominalTunai
    metodePembayaran.equals("Tunai", ignoreCase = true) -> totalBayar
    else -> 0L
}

fun Transaksi.effectiveQris(): Long = when {
    isVoid -> 0L
    nominalTunai > 0L || nominalQris > 0L -> nominalQris
    !metodePembayaran.equals("Tunai", ignoreCase = true) -> totalBayar
    else -> 0L
}

@Entity(
    tableName = "detail_transaksi",
    foreignKeys = [
        ForeignKey(
            entity = Transaksi::class,
            parentColumns = ["id"],
            childColumns = ["transaksiId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("transaksiId")]
)
data class DetailTransaksi(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transaksiId: Long,
    val menuId: Long,
    val namaMenu: String,
    val qty: Int,
    val hargaSatuanMenu: Long,
    val addOnsSummary: String,
    val hargaTambahanAddOn: Long,
    val catatan: String,
    val subtotalItem: Long,
    val hppPerUnit: Long,
    val totalHppItem: Long,
    val rincianPotongBahan: String // JSON array of PotonganBahanItem
)

data class TransaksiWithDetails(
    @Embedded val transaksi: Transaksi,
    @Relation(
        parentColumn = "id",
        entityColumn = "transaksiId"
    )
    val details: List<DetailTransaksi>
)

data class PotonganBahanItem(
    val bahanId: Long,
    val namaBahan: String,
    val satuan: String,
    val jumlahTerpotong: Double,
    val nilaiHpp: Long
) {
    companion object {
        fun toJson(items: List<PotonganBahanItem>): String {
            val array = JSONArray()
            items.forEach { item ->
                val obj = JSONObject().apply {
                    put("bahanId", item.bahanId)
                    put("namaBahan", item.namaBahan)
                    put("satuan", item.satuan)
                    put("jumlahTerpotong", item.jumlahTerpotong)
                    put("nilaiHpp", item.nilaiHpp)
                }
                array.put(obj)
            }
            return array.toString()
        }

        fun fromJson(json: String): List<PotonganBahanItem> {
            if (json.isBlank()) return emptyList()
            return try {
                val array = JSONArray(json)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        add(
                            PotonganBahanItem(
                                bahanId = obj.optLong("bahanId", 0L),
                                namaBahan = obj.optString("namaBahan", ""),
                                satuan = obj.optString("satuan", "gram"),
                                jumlahTerpotong = obj.optDouble("jumlahTerpotong", 0.0),
                                nilaiHpp = obj.optLong("nilaiHpp", 0L)
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
