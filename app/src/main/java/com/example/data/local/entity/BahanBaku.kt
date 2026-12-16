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

object BahanSatuan {
    const val GRAM = "gram"
    const val KG = "kg"
    const val ML = "ml"
    const val LITER = "liter"
    const val PCS = "pcs"
    const val BIJI = "biji"
    const val PACK = "pack"
    const val BOTOL = "botol"
    const val SACHET = "sachet"
    const val LEMBAR = "lembar"

    const val DEFAULT = GRAM

    val OPTIONS: List<String> = listOf(
        GRAM,
        KG,
        ML,
        LITER,
        PCS,
        BIJI,
        PACK,
        BOTOL,
        SACHET,
        LEMBAR
    )

    private val ALIAS_MAP: Map<String, String> = mapOf(
        "g" to GRAM,
        "gr" to GRAM,
        "gm" to GRAM,
        "gram" to GRAM,
        "grams" to GRAM,
        "kg" to KG,
        "kgs" to KG,
        "kilo" to KG,
        "kilogram" to KG,
        "kilograms" to KG,
        "kilo gram" to KG,
        "ml" to ML,
        "cc" to ML,
        "mililiter" to ML,
        "mili liter" to ML,
        "milliliter" to ML,
        "milliliters" to ML,
        "l" to LITER,
        "lt" to LITER,
        "ltr" to LITER,
        "liter" to LITER,
        "liters" to LITER,
        "litre" to LITER,
        "litres" to LITER,
        "pc" to PCS,
        "pcs" to PCS,
        "piece" to PCS,
        "pieces" to PCS,
        "buah" to PCS,
        "bh" to PCS,
        "unit" to PCS,
        "biji" to BIJI,
        "bj" to BIJI,
        "butir" to BIJI,
        "seed" to BIJI,
        "seeds" to BIJI,
        "pack" to PACK,
        "packs" to PACK,
        "pak" to PACK,
        "pck" to PACK,
        "bungkus" to PACK,
        "bks" to PACK,
        "botol" to BOTOL,
        "btl" to BOTOL,
        "bottle" to BOTOL,
        "bottles" to BOTOL,
        "sachet" to SACHET,
        "sachets" to SACHET,
        "sct" to SACHET,
        "sch" to SACHET,
        "lembar" to LEMBAR,
        "lbr" to LEMBAR,
        "sheet" to LEMBAR,
        "sheets" to LEMBAR
    )

    fun normalize(raw: String?, fallback: String = DEFAULT): String {
        val cleaned = raw?.trim().orEmpty()
        if (cleaned.isEmpty()) return fallback
        val key = cleaned
            .lowercase()
            .replace(Regex("\\s+"), " ")
            .trimEnd('.')
        return ALIAS_MAP[key] ?: cleaned.lowercase()
    }
}

@Entity(
    tableName = "bahan_baku",
    indices = [Index(value = ["nama"], unique = true)]
)
data class BahanBaku(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nama: String,
    val satuan: String, // "gram", "kg", "ml", "liter", "pcs", "biji", "pack", "botol", "sachet", "lembar"
    val stok: Double,
    val hargaModalPerSatuan: Double,
    val batasMinimum: Double = if (satuan.equals("pcs", ignoreCase = true)) 15.0 else 150.0,
    val pakaiKemasan: Boolean = false,
    val namaKemasan: String = "Kemasan",
    val isiPerKemasan: Double = 1.0,
    val kategori: String = BahanKategori.DEFAULT,
    val updatedAt: Long = System.currentTimeMillis()
)
