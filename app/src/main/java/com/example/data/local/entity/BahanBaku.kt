package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bahan_baku",
    indices = [Index(value = ["nama"], unique = true)]
)
data class BahanBaku(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nama: String,
    val satuan: String, // "gram", "ml", "kg", atau "pcs"
    val stok: Double,
    val hargaModalPerSatuan: Double,
    val batasMinimum: Double = if (satuan.equals("pcs", ignoreCase = true)) 15.0 else 150.0,
    val pakaiKemasan: Boolean = false,
    val namaKemasan: String = "Kemasan",
    val isiPerKemasan: Double = 1.0,
    val updatedAt: Long = System.currentTimeMillis()
)
