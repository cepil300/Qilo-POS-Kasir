package com.example.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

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
    val pembulatanRupiah: Long = 0L,
    val isVoid: Boolean = false,
    val alasanVoid: String = "",
    val waktuVoid: Long = 0L,
    val voidOleh: String = "",
    val isSynced: Boolean = false,
    val cloudId: String = UUID.randomUUID().toString(),
    val keteranganDiskon: String = ""
) {
    val diskon: Long
        get() = diskonRupiah

    val profit: Long
        get() = effectiveProfit()
}

fun Transaksi.effectiveProfit(): Long =
    if (isVoid) 0L else (subtotal - diskonRupiah) - totalHpp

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

@Serializable
data class PotonganBahanItem(
    val bahanId: Long = 0L,
    val namaBahan: String = "",
    val satuan: String = "gram",
    val jumlahTerpotong: Double = 0.0,
    val nilaiHpp: Long = 0L
) {
    companion object {
        private val jsonCodec = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            isLenient = true
            coerceInputValues = true
        }

        fun toJson(items: List<PotonganBahanItem>): String {
            return jsonCodec.encodeToString(items)
        }

        fun fromJson(json: String): List<PotonganBahanItem> {
            if (json.isBlank()) return emptyList()
            return try {
                jsonCodec.decodeFromString<List<PotonganBahanItem>>(json)
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
