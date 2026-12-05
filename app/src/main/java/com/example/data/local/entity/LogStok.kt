package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "log_stok")
data class LogStok(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: Long,
    val namaItem: String,
    val satuan: String,
    val tipeAksi: String, // "INPUT_STOK", "KULAKAN", "RESTOCK", atau "OPNAME"
    val kategoriItem: String = "Bahan Baku", // "Bahan Baku" atau "Produk Jadi"
    val jumlahTambah: Double,
    val stokSebelum: Double,
    val stokSesudah: Double,
    val totalHargaBeli: Long,
    val qtyKemasan: Double? = null,
    val isiPerKemasan: Double? = null,
    val catatan: String = "",
    val waktu: Long = System.currentTimeMillis(),
    val cloudId: String = UUID.randomUUID().toString()
)
