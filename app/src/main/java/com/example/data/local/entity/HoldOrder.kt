package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@Entity(tableName = "hold_order")
data class HoldOrder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val namaPelangganAtauMeja: String,
    val waktuHold: Long = System.currentTimeMillis(),
    val itemsJson: String,
    val tipeDiskon: String = "NOMINAL",
    val nilaiDiskon: Long = 0L,
    val totalEstimasi: Long,
    val tipePesanan: String = "Dine-In",
    val nomorMeja: String = "",
    val cloudId: String = UUID.randomUUID().toString(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class HoldOrderItemDraft(
    val menuId: Long,
    val namaMenu: String,
    val hargaMenu: Long,
    val addOnIds: List<Long>,
    val addOnsSummary: String,
    val hargaTambahanAddOn: Long,
    val catatan: String,
    val qty: Int
) {
    companion object {
        fun toJson(items: List<HoldOrderItemDraft>): String {
            val array = JSONArray()
            items.forEach { item ->
                val addOnArray = JSONArray()
                item.addOnIds.forEach { addOnArray.put(it) }
                val obj = JSONObject().apply {
                    put("menuId", item.menuId)
                    put("namaMenu", item.namaMenu)
                    put("hargaMenu", item.hargaMenu)
                    put("addOnIds", addOnArray)
                    put("addOnsSummary", item.addOnsSummary)
                    put("hargaTambahanAddOn", item.hargaTambahanAddOn)
                    put("catatan", item.catatan)
                    put("qty", item.qty)
                }
                array.put(obj)
            }
            return array.toString()
        }

        fun fromJson(json: String): List<HoldOrderItemDraft> {
            if (json.isBlank()) return emptyList()
            return try {
                val array = JSONArray(json)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        val addOnJson = obj.optJSONArray("addOnIds") ?: JSONArray()
                        val addOnIds = buildList {
                            for (j in 0 until addOnJson.length()) {
                                add(addOnJson.getLong(j))
                            }
                        }
                        add(
                            HoldOrderItemDraft(
                                menuId = obj.getLong("menuId"),
                                namaMenu = obj.getString("namaMenu"),
                                hargaMenu = obj.getLong("hargaMenu"),
                                addOnIds = addOnIds,
                                addOnsSummary = obj.optString("addOnsSummary", ""),
                                hargaTambahanAddOn = obj.optLong("hargaTambahanAddOn", 0L),
                                catatan = obj.optString("catatan", ""),
                                qty = obj.optInt("qty", 1)
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
