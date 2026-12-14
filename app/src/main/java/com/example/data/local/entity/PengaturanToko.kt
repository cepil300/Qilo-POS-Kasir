package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pengaturan_toko")
data class PengaturanToko(
    @PrimaryKey val id: Int = 1,
    val namaToko: String = "Qilo",
    val alamatDanTelepon: String = "Jl. Kopi Nusantara No. 12",
    val nomorHp: String = "0812-3456-7890",
    val headerTambahan: String = "Specialty Coffee & Eatery",
    val footerStruk: String = "Terima kasih atas kunjungan Anda!\nWiFi: Qilo_Guest / qilo1234",
    val logoPath: String = "",
    val tampilkanLogo: Boolean = false,
    val defaultPrinterName: String = "",
    val defaultPrinterAddress: String = "",
    val kitchenPrinterName: String = "",
    val kitchenPrinterAddress: String = "",
    val autoPrintStruk: Boolean = true,
    val jumlahSalinanStruk: Int = 1,
    val autoPrintTiketDapur: Boolean = false,
    val defaultKasirGrid: Boolean = false,
    val notifStokMenipis: Boolean = true,
    val persenStokMenipis: Int = 20,
    val lastBackupAt: Long = 0L,
    val themeMode: String = "LIGHT",
    val accentTheme: String = "QILO_BLUE",
    val ownerPin: String = "",
    val activeRole: String = "OWNER",
    val activeKaryawanNama: String = "Pemilik",
    val securityQuestion: String = "",
    val securityAnswer: String = "",
    val backupFolderUri: String = "",
    val backupFolderLabel: String = "",
    val qrisImagePath: String = "",
    val qrisStaticPayload: String = "",
    val pajakPersen: Double = 0.0,
    val serviceChargePersen: Double = 0.0,
    val cashRoundingStep: Int = 0,
    val cashRoundingMode: String = "NEAREST",
    val shiftUseModalAwal: Boolean = true,
    val namaPemilik: String = "Pemilik",
    val userId: String = "",
    val userEmail: String = "",
    val username: String = "",
    val autoSyncEnabled: Boolean = true,
    val lastSyncTime: Long = 0L,
    val updatedAt: Long = 0L
)

fun PengaturanToko.hasOwnerPin(): Boolean =
    ownerPin.length in 5..6 && ownerPin.all { it.isDigit() }

fun PengaturanToko.resolvedNamaPemilik(): String =
    namaPemilik.trim().ifBlank { "Pemilik" }

