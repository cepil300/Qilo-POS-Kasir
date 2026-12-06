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
    val updatedAt: Long = System.currentTimeMillis(),
    val keteranganDiskon: String = ""
)

data class HoldOrderItemDraft(
    val menuId: Long,
    val namaMenu: String,
    val hargaMenu: Long,
    val addOnIds: List<Long>,
    val addOnsSummary: String,
    val hargaTambahanAddOn: Long,
    val catatan: String,
    val qty: Int,
    val noOrder: String = ""
) {
    companion object {
        private val qlOrderCodeRegex = Regex("""(?<![A-Z0-9])(QL-[A-Z0-9]{4})(?![A-Z0-9])""", RegexOption.IGNORE_CASE)
        private val webOrderCodeRegex = Regex("""(?<![A-Z0-9])(WEB-[A-Z0-9]{2,16})(?![A-Z0-9])""", RegexOption.IGNORE_CASE)

        fun isOnlineQueueOrderCode(code: String?): Boolean {
            val clean = code?.trim().orEmpty()
            return clean.startsWith("QL-", ignoreCase = true) ||
                clean.startsWith("WEB-", ignoreCase = true)
        }

        fun extractWebOrderCode(raw: String?): String {
            if (raw.isNullOrBlank()) return ""
            qlOrderCodeRegex.find(raw)?.groupValues?.getOrNull(1)?.uppercase()?.let { return it }
            return webOrderCodeRegex.find(raw)?.groupValues?.getOrNull(1)?.uppercase().orEmpty()
        }

        fun deriveWebOrderCodeFromIdOrTime(
            id: String?,
            cloudId: String?,
            timestampMillis: Long
        ): String {
            val rawId = id?.trim().orEmpty().ifBlank { cloudId?.trim().orEmpty() }
            val digits = rawId.filter { it.isDigit() }
            val alnum = rawId.replace("-", "").filter { it.isLetterOrDigit() }
            val suffix = when {
                rawId.isNotBlank() && rawId.all { it.isDigit() } ->
                    rawId.takeLast(5).padStart(5, '0')
                digits.length >= 5 ->
                    digits.takeLast(5)
                alnum.length >= 5 ->
                    alnum.takeLast(5).uppercase()
                timestampMillis > 0L ->
                    timestampMillis.toString().takeLast(5).padStart(5, '0')
                else -> "00000"
            }
            return "WEB-$suffix"
        }

        fun extractOrderCodeFromItemsJson(itemsJson: String): String {
            if (itemsJson.isBlank()) return ""
            val fromDraft = fromJson(itemsJson)
                .firstNotNullOfOrNull { it.noOrder.trim().takeIf(String::isNotBlank) }
            if (!fromDraft.isNullOrBlank()) {
                return extractWebOrderCode(fromDraft).ifBlank { fromDraft }
            }
            return extractWebOrderCode(itemsJson)
        }

        fun attachOrderCodeToItemsJson(itemsJson: String, orderCode: String): String {
            val cleanCode = orderCode.trim()
            if (cleanCode.isBlank() || itemsJson.isBlank()) return itemsJson
            val drafts = fromJson(itemsJson)
            if (drafts.isEmpty()) return itemsJson
            val updated = drafts.map { draft ->
                if (draft.noOrder.equals(cleanCode, ignoreCase = true)) {
                    draft
                } else {
                    draft.copy(noOrder = cleanCode)
                }
            }
            return toJson(updated)
        }

        fun resolveDisplayOrderNumber(hold: HoldOrder): String {
            val fromItems = extractOrderCodeFromItemsJson(hold.itemsJson)
            if (fromItems.isNotBlank()) return fromItems

            val fromCloud = extractWebOrderCode(hold.cloudId)
            if (fromCloud.isNotBlank()) return fromCloud

            val fromCustomer = extractWebOrderCode(hold.namaPelangganAtauMeja)
            if (fromCustomer.isNotBlank()) return fromCustomer

            return if (hold.id > 0L) {
                "#ORD-${hold.id.toString().padStart(4, '0')}"
            } else {
                val shortCode = hold.cloudId
                    .filter { it.isLetterOrDigit() }
                    .take(4)
                    .uppercase()
                    .ifBlank { "0000" }
                "#ORD-$shortCode"
            }
        }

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
                    if (item.noOrder.isNotBlank()) {
                        put("noOrder", item.noOrder.trim())
                    }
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
                        val addOnJson = obj.optJSONArray("addOnIds")
                            ?: obj.optJSONArray("add_on_ids")
                            ?: JSONArray()
                        val addOnIds = buildList {
                            for (j in 0 until addOnJson.length()) {
                                val idVal = addOnJson.optLong(j, 0L)
                                if (idVal > 0L) add(idVal)
                            }
                        }
                        val namaMenu = obj.optString("namaMenu", "")
                            .ifBlank { obj.optString("nama_menu", "") }
                            .ifBlank { obj.optString("menu_name", "") }
                            .ifBlank { obj.optString("nama", "") }
                            .ifBlank { obj.optString("name", "") }
                        val menuId = when {
                            obj.has("menuId") -> obj.optLong("menuId", 0L)
                            obj.has("menu_id") -> obj.optLong("menu_id", 0L)
                            else -> 0L
                        }
                        val hargaMenu = when {
                            obj.has("hargaMenu") -> obj.optLong("hargaMenu", 0L)
                            obj.has("harga_menu") -> obj.optLong("harga_menu", 0L)
                            obj.has("harga_jual") -> obj.optLong("harga_jual", 0L)
                            obj.has("harga") -> obj.optLong("harga", 0L)
                            else -> obj.optLong("price", 0L)
                        }
                        val qty = when {
                            obj.has("qty") -> obj.optInt("qty", 1)
                            obj.has("quantity") -> obj.optInt("quantity", 1)
                            else -> obj.optInt("jumlah", 1)
                        }.coerceAtLeast(1)
                        val addOnsSummary = obj.optString("addOnsSummary", "")
                            .ifBlank { obj.optString("add_ons_summary", "") }
                            .ifBlank { obj.optString("addons_summary", "") }
                        val hargaTambahanAddOn = when {
                            obj.has("hargaTambahanAddOn") -> obj.optLong("hargaTambahanAddOn", 0L)
                            obj.has("harga_tambahan_add_on") -> obj.optLong("harga_tambahan_add_on", 0L)
                            else -> obj.optLong("addon_price", 0L)
                        }
                        val catatan = obj.optString("catatan", "")
                            .ifBlank { obj.optString("note", "") }
                            .ifBlank { obj.optString("notes", "") }
                        val noOrder = obj.optString("noOrder", "")
                            .ifBlank { obj.optString("no_order", "") }
                            .ifBlank { obj.optString("kodeAntrean", "") }
                            .ifBlank { obj.optString("kode_antrean", "") }
                            .ifBlank { obj.optString("orderNumber", "") }
                            .ifBlank { obj.optString("order_number", "") }
                            .ifBlank { obj.optString("kodeOrder", "") }
                            .ifBlank { obj.optString("kode_order", "") }
                            .ifBlank { obj.optString("queueCode", "") }
                            .ifBlank { obj.optString("queue_code", "") }
                            .ifBlank { obj.optString("nomorAntrean", "") }
                            .ifBlank { obj.optString("nomor_antrean", "") }
                            .ifBlank { obj.optString("orderCode", "") }
                            .ifBlank { obj.optString("order_code", "") }
                            .trim()
                        add(
                            HoldOrderItemDraft(
                                menuId = menuId,
                                namaMenu = namaMenu,
                                hargaMenu = hargaMenu,
                                addOnIds = addOnIds,
                                addOnsSummary = addOnsSummary,
                                hargaTambahanAddOn = hargaTambahanAddOn,
                                catatan = catatan,
                                qty = qty,
                                noOrder = noOrder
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
