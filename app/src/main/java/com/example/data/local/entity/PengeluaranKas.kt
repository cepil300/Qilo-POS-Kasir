package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "pengeluaran_kas")
data class PengeluaranKas(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val waktu: Long = System.currentTimeMillis(),
    val keterangan: String,
    val nominal: Long,
    val metodePembayaran: String = "Cash",
    val cloudId: String = UUID.randomUUID().toString()
)

@Entity(tableName = "log_waste")
data class LogWaste(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bahanId: Long,
    val namaBahan: String,
    val satuan: String,
    val jumlahRusak: Double,
    val nilaiKerugianHpp: Long,
    val alasan: String,
    val waktu: Long = System.currentTimeMillis(),
    val cloudId: String = UUID.randomUUID().toString()
)
