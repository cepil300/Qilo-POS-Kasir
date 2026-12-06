package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "menu")
data class Menu(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cloudId: String = "",
    val nama: String,
    val kategori: String = "Kopi",
    val hargaJual: Long,
    val isActive: Boolean = true,
    @ColumnInfo(name = "is_available", defaultValue = "1")
    val isAvailable: Boolean = true,
    val hasAddOn: Boolean = false,
    val isProdukJadi: Boolean = false,
    val stokLangsung: Double = 0.0,
    val stokMinimumLangsung: Double = 5.0,
    val hppLangsung: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "menu_add_on_cross_ref",
    primaryKeys = ["menuId", "addOnId"],
    foreignKeys = [
        ForeignKey(
            entity = Menu::class,
            parentColumns = ["id"],
            childColumns = ["menuId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AddOn::class,
            parentColumns = ["id"],
            childColumns = ["addOnId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("menuId"), Index("addOnId")]
)
data class MenuAddOnCrossRef(
    val menuId: Long,
    val addOnId: Long
)

@Entity(
    tableName = "resep_menu",
    foreignKeys = [
        ForeignKey(
            entity = Menu::class,
            parentColumns = ["id"],
            childColumns = ["menuId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = BahanBaku::class,
            parentColumns = ["id"],
            childColumns = ["bahanId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("menuId"), Index("bahanId")]
)
data class ResepMenu(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val menuId: Long,
    val bahanId: Long,
    val jumlahPakai: Double
)

data class ResepMenuDetail(
    @Embedded val resep: ResepMenu,
    @Relation(
        parentColumn = "bahanId",
        entityColumn = "id"
    )
    val bahan: BahanBaku
)

data class MenuWithResep(
    @Embedded val menu: Menu,
    @Relation(
        entity = ResepMenu::class,
        parentColumn = "id",
        entityColumn = "menuId"
    )
    val resepList: List<ResepMenuDetail>,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = MenuAddOnCrossRef::class,
            parentColumn = "menuId",
            entityColumn = "addOnId"
        )
    )
    val allowedAddOns: List<AddOn> = emptyList()
)
