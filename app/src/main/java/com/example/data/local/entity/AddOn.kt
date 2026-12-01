package com.example.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "add_on")
data class AddOn(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nama: String,
    val hargaTambahan: Long,
    val isActive: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "resep_add_on",
    foreignKeys = [
        ForeignKey(
            entity = AddOn::class,
            parentColumns = ["id"],
            childColumns = ["addOnId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = BahanBaku::class,
            parentColumns = ["id"],
            childColumns = ["bahanId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("addOnId"), Index("bahanId")]
)
data class ResepAddOn(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val addOnId: Long,
    val bahanId: Long,
    val jumlahPakai: Double
)

data class ResepAddOnDetail(
    @Embedded val resep: ResepAddOn,
    @Relation(
        parentColumn = "bahanId",
        entityColumn = "id"
    )
    val bahan: BahanBaku
)

data class AddOnWithResep(
    @Embedded val addOn: AddOn,
    @Relation(
        entity = ResepAddOn::class,
        parentColumn = "id",
        entityColumn = "addOnId"
    )
    val resepList: List<ResepAddOnDetail>
)
