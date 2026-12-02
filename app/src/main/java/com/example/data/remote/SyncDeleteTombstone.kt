package com.example.data.remote

import android.content.Context
import com.example.util.DeviceIdentityManager
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import kotlin.math.abs

@Serializable
data class SyncDeleteTombstone(
    val id: String = UUID.randomUUID().toString(),
    val table: String,
    val userId: String = "",
    val remoteId: String = "",
    val cloudId: String = "",
    val localId: Long = 0L,
    val nameKey: String = "",
    val secondaryId: String = "",
    val timestampKey: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

object SyncDeleteTombstoneStore {
    private const val PREFS_NAME = "qilo_sync_delete_tombstones"
    private const val KEY_PREFIX = "tombstones_"

    private val lock = Any()
    private val memoryStore = mutableMapOf<String, MutableList<SyncDeleteTombstone>>()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    fun getTombstones(userId: String): List<SyncDeleteTombstone> {
        val cleanUserId = userId.trim()
        if (cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return emptyList()
        synchronized(lock) {
            return readLocked(cleanUserId).toList()
        }
    }

    fun addTombstone(userId: String, tombstone: SyncDeleteTombstone) {
        val cleanUserId = userId.trim()
        if (cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return
        val normalized = tombstone.copy(
            userId = cleanUserId,
            table = tombstone.table.trim().lowercase(),
            remoteId = tombstone.remoteId.trim(),
            cloudId = tombstone.cloudId.trim(),
            nameKey = tombstone.nameKey.trim(),
            secondaryId = tombstone.secondaryId.trim()
        )
        synchronized(lock) {
            val current = readLocked(cleanUserId).toMutableList()
            current.removeAll { existing -> isSameTarget(existing, normalized) }
            current.add(normalized)
            writeLocked(cleanUserId, current)
        }
    }

    fun removeTombstone(userId: String, tombstoneId: String) {
        val cleanUserId = userId.trim()
        if (cleanUserId.isBlank() || tombstoneId.isBlank()) return
        synchronized(lock) {
            val current = readLocked(cleanUserId).toMutableList()
            val changed = current.removeAll { it.id == tombstoneId }
            if (changed) {
                writeLocked(cleanUserId, current)
            }
        }
    }

    fun clearMatchingOnSuccess(
        userId: String,
        table: String,
        remoteIds: Set<String> = emptySet(),
        cloudId: String = "",
        localId: Long = 0L,
        nameKey: String = "",
        timestampKey: Long = 0L
    ) {
        val cleanUserId = userId.trim()
        val cleanTable = table.trim().lowercase()
        val cleanCloud = cloudId.trim()
        val cleanName = nameKey.trim()
        if (cleanUserId.isBlank() || cleanTable.isBlank()) return
        synchronized(lock) {
            val current = readLocked(cleanUserId).toMutableList()
            val changed = current.removeAll { t ->
                if (t.table != cleanTable) return@removeAll false
                val idMatch = (t.remoteId.isNotBlank() && remoteIds.any { it.equals(t.remoteId, ignoreCase = true) }) ||
                    (cleanCloud.isNotBlank() && t.cloudId.equals(cleanCloud, ignoreCase = true)) ||
                    (localId > 0L && t.localId == localId && (timestampKey <= 0L || t.timestampKey <= 0L || abs(t.timestampKey - timestampKey) <= 2000L)) ||
                    (cleanName.isNotBlank() && t.nameKey.equals(cleanName, ignoreCase = true) && (timestampKey <= 0L || t.timestampKey <= 0L || abs(t.timestampKey - timestampKey) <= 2000L))
                idMatch
            }
            if (changed) {
                writeLocked(cleanUserId, current)
            }
        }
    }

    fun clearMatchingForRecreatedEntity(
        userId: String,
        table: String,
        localId: Long = 0L,
        cloudId: String = "",
        nameKey: String = ""
    ) {
        val cleanUserId = userId.trim()
        val cleanTable = table.trim().lowercase()
        val cleanCloud = cloudId.trim()
        val cleanName = nameKey.trim()
        if (cleanUserId.isBlank() || cleanTable.isBlank()) return
        synchronized(lock) {
            val current = readLocked(cleanUserId).toMutableList()
            val changed = current.removeAll { t ->
                t.table == cleanTable && (
                    (cleanCloud.isNotBlank() && (t.cloudId.equals(cleanCloud, ignoreCase = true) || t.remoteId.equals(cleanCloud, ignoreCase = true))) ||
                        (localId > 0L && t.localId == localId) ||
                        (cleanName.isNotBlank() && t.nameKey.equals(cleanName, ignoreCase = true))
                    )
            }
            if (changed) {
                writeLocked(cleanUserId, current)
            }
        }
    }

    fun clearAllForUser(userId: String) {
        val cleanUserId = userId.trim()
        if (cleanUserId.isBlank()) return
        synchronized(lock) {
            memoryStore.remove(cleanUserId)
            val ctx = DeviceIdentityManager.getAppContextOrNull() ?: return
            runCatching {
                ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .remove("$KEY_PREFIX$cleanUserId")
                    .apply()
            }
        }
    }

    fun clearAllForTest() {
        synchronized(lock) {
            memoryStore.clear()
            val ctx = DeviceIdentityManager.getAppContextOrNull() ?: return
            runCatching {
                ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                    .apply()
            }
        }
    }

    fun matchesKaryawan(tombstones: List<SyncDeleteTombstone>, dto: KaryawanSyncDto): Boolean =
        tombstones.any { t ->
            t.table == "karyawan" && (
                (dto.id.isNotBlank() && t.remoteId.equals(dto.id, ignoreCase = true)) ||
                    (dto.localId > 0L && t.localId == dto.localId) ||
                    (dto.nama.isNotBlank() && t.nameKey.equals(dto.nama.trim(), ignoreCase = true))
                )
        }

    fun matchesKategori(tombstones: List<SyncDeleteTombstone>, dto: KategoriSyncDto): Boolean =
        tombstones.any { t ->
            t.table == "kategori" && (
                (dto.id.isNotBlank() && t.remoteId.equals(dto.id, ignoreCase = true)) ||
                    (dto.localId > 0L && t.localId == dto.localId) ||
                    (dto.nama.isNotBlank() && t.nameKey.equals(dto.nama.trim(), ignoreCase = true))
                )
        }

    fun matchesBahan(tombstones: List<SyncDeleteTombstone>, dto: BahanBakuSyncDto): Boolean =
        tombstones.any { t ->
            t.table == "bahan_baku" && (
                (dto.id.isNotBlank() && t.remoteId.equals(dto.id, ignoreCase = true)) ||
                    (dto.localId > 0L && t.localId == dto.localId) ||
                    (dto.nama.isNotBlank() && t.nameKey.equals(dto.nama.trim(), ignoreCase = true))
                )
        }

    fun matchesMenu(tombstones: List<SyncDeleteTombstone>, dto: MenuSyncDto): Boolean {
        val remoteCloud = dto.cloudId.trim().ifBlank { dto.id.trim() }
        return tombstones.any { t ->
            t.table == "menus" && (
                (dto.id.isNotBlank() && (t.remoteId.equals(dto.id, ignoreCase = true) || t.cloudId.equals(dto.id, ignoreCase = true))) ||
                    (remoteCloud.isNotBlank() && (t.cloudId.equals(remoteCloud, ignoreCase = true) || t.remoteId.equals(remoteCloud, ignoreCase = true))) ||
                    (dto.localId > 0L && t.localId == dto.localId) ||
                    (dto.nama.isNotBlank() && t.nameKey.equals(dto.nama.trim(), ignoreCase = true))
                )
        }
    }

    fun matchesAddOn(tombstones: List<SyncDeleteTombstone>, dto: AddOnSyncDto): Boolean =
        tombstones.any { t ->
            t.table == "add_ons" && (
                (dto.id.isNotBlank() && t.remoteId.equals(dto.id, ignoreCase = true)) ||
                    (dto.localId > 0L && t.localId == dto.localId) ||
                    (dto.nama.isNotBlank() && t.nameKey.equals(dto.nama.trim(), ignoreCase = true))
                )
        }

    fun matchesPengeluaranKas(tombstones: List<SyncDeleteTombstone>, dto: PengeluaranKasSyncDto): Boolean {
        val remoteCloud = dto.cloudId.trim().ifBlank { dto.id.trim() }
        val rWaktu = if (dto.waktu > 0L) dto.waktu else dto.tanggal
        return tombstones.any { t ->
            t.table == "pengeluaran_kas" && (
                (remoteCloud.isNotBlank() && (t.cloudId.equals(remoteCloud, ignoreCase = true) || t.remoteId.equals(remoteCloud, ignoreCase = true))) ||
                    (dto.localId > 0L && t.localId == dto.localId && (rWaktu <= 0L || t.timestampKey <= 0L || abs(rWaktu - t.timestampKey) <= 2000L)) ||
                    (t.timestampKey > 0L && abs(rWaktu - t.timestampKey) <= 2000L &&
                        dto.keterangan.trim().equals(t.nameKey, ignoreCase = true) &&
                        dto.nominal.toString() == t.secondaryId)
                )
        }
    }

    fun matchesHoldOrder(tombstones: List<SyncDeleteTombstone>, dto: HoldOrderSyncDto): Boolean {
        val remoteCloud = dto.cloudId.trim().ifBlank { dto.id.trim() }
        val rWaktu = dto.resolvedWaktuHold()
        val rLabel = dto.resolvedLabel()
        return tombstones.any { t ->
            t.table == "hold_orders" && (
                (remoteCloud.isNotBlank() && (t.cloudId.equals(remoteCloud, ignoreCase = true) || t.remoteId.equals(remoteCloud, ignoreCase = true))) ||
                    (dto.localId > 0L && t.localId == dto.localId && (rWaktu <= 0L || t.timestampKey <= 0L || abs(rWaktu - t.timestampKey) <= 2000L)) ||
                    (t.timestampKey > 0L && abs(rWaktu - t.timestampKey) <= 2000L &&
                        rLabel.equals(t.nameKey, ignoreCase = true))
                )
        }
    }

    private fun isSameTarget(a: SyncDeleteTombstone, b: SyncDeleteTombstone): Boolean {
        if (a.table != b.table) return false
        if (a.remoteId.isNotBlank() && a.remoteId.equals(b.remoteId, ignoreCase = true)) return true
        if (a.cloudId.isNotBlank() && a.cloudId.equals(b.cloudId, ignoreCase = true)) return true
        if (a.localId > 0L && a.localId == b.localId &&
            (a.timestampKey <= 0L || b.timestampKey <= 0L || abs(a.timestampKey - b.timestampKey) <= 2000L)
        ) {
            return true
        }
        return a.nameKey.isNotBlank() && a.nameKey.equals(b.nameKey, ignoreCase = true) &&
            (a.timestampKey <= 0L || b.timestampKey <= 0L || abs(a.timestampKey - b.timestampKey) <= 2000L)
    }

    private fun readLocked(userId: String): List<SyncDeleteTombstone> {
        memoryStore[userId]?.let { return it }
        val ctx = DeviceIdentityManager.getAppContextOrNull() ?: return emptyList()
        val raw = runCatching {
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString("$KEY_PREFIX$userId", null)
        }.getOrNull() ?: return emptyList()
        val decoded = runCatching {
            json.decodeFromString<List<SyncDeleteTombstone>>(raw)
        }.getOrDefault(emptyList())
        memoryStore[userId] = decoded.toMutableList()
        return decoded
    }

    private fun writeLocked(userId: String, items: List<SyncDeleteTombstone>) {
        memoryStore[userId] = items.toMutableList()
        val ctx = DeviceIdentityManager.getAppContextOrNull() ?: return
        runCatching {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            if (items.isEmpty()) {
                prefs.remove("$KEY_PREFIX$userId")
            } else {
                prefs.putString("$KEY_PREFIX$userId", json.encodeToString(items))
            }
            prefs.apply()
        }
    }
}
