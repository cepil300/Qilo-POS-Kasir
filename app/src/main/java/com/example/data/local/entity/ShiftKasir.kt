package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "shift_kasir")
data class ShiftKasir(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val namaKasir: String = "Pemilik",
    val waktuBuka: Long = System.currentTimeMillis(),
    val waktuTutup: Long = 0L,
    val modalAwal: Long = 0L,
    val totalPenjualanTunai: Long = 0L,
    val totalPenjualanQris: Long = 0L,
    val totalKasKecilCash: Long = 0L,
    val uangDiharapkan: Long = 0L,
    val uangFisikAkhir: Long = 0L,
    val selisih: Long = 0L,
    val jumlahTransaksi: Int = 0,
    val status: String = "BUKA", // "BUKA" atau "TUTUP"
    val catatanBuka: String = "",
    val catatanTutup: String = "",
    val cloudId: String = UUID.randomUUID().toString(),
    val deviceId: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

data class ShiftLiveSummary(
    val activeShift: ShiftKasir? = null,
    val recentClosedShifts: List<ShiftKasir> = emptyList(),
    val modalAwal: Long = 0L,
    val penjualanTunai: Long = 0L,
    val penjualanQris: Long = 0L,
    val totalOmzet: Long = 0L,
    val kasKecilCash: Long = 0L,
    val uangDiharapkan: Long = 0L,
    val jumlahTransaksi: Int = 0
) {
    val isShiftOpen: Boolean
        get() = activeShift != null && activeShift.status == "BUKA"
}
