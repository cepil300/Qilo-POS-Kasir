package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "karyawan")
data class Karyawan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nama: String,
    val pin: String, // 4-6 digit angka
    val isActive: Boolean = true,
    val updatedAt: Long = 0L
)
