package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object BahanKategori {
    const val SEMUA = "Semua"
    const val BAHAN_UTAMA = "Bahan Utama"
    const val PEMANIS = "Pemanis"
    const val SYRUP_DAN_SAUS = "Syrup & Saus"
    const val BUBUK_MINUMAN = "Bubuk Minuman"
    const val PENDUKUNG_DAN_CUP = "Pendukung & Cup"

    const val DEFAULT = BAHAN_UTAMA

    val OPTIONS: List<String> = listOf(
        BAHAN_UTAMA,
        PEMANIS,
        SYRUP_DAN_SAUS,
        BUBUK_MINUMAN,
        PENDUKUNG_DAN_CUP
    )

    val FILTER_OPTIONS: List<String> = listOf(SEMUA) + OPTIONS

    fun normalize(raw: String?): String {
        val cleaned = raw?.trim().orEmpty()
        if (cleaned.isEmpty()) return DEFAULT
        return OPTIONS.firstOrNull { it.equals(cleaned, ignoreCase = true) } ?: DEFAULT
    }

    fun testTagSuffix(kategori: String): String =
        kategori.lowercase()
            .replace("&", " ")
            .trim()
            .replace(Regex("\\s+"), "_")
            .replace(Regex("[^a-z0-9_]"), "")
}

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
    val kategori: String = BahanKategori.DEFAULT,
    val updatedAt: Long = System.currentTimeMillis()
)
