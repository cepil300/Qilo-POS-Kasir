package com.example.data.remote

import android.content.Context
import com.example.util.DeviceIdentityManager
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PendingSyncEntry(
    val table: String,
    val localId: Long = 0L,
    val cloudId: String = "",
    val updatedAt: Long = 0L,
    val unconfirmedOnServer: Boolean = false,
    val needsFullRowUpsert: Boolean = true
)

object PendingSyncStore {
    const val TABLE_MENUS = "menus"
    const val TABLE_BAHAN = "bahan_baku"
    const val TABLE_KATEGORI = "kategori"
    const val TABLE_ADD_ONS = "add_ons"
    const val TABLE_KARYAWAN = "karyawan"
    const val TABLE_PROFILES = "profiles"
    const val TABLE_SHIFT = "shift_kasir"
    const val TABLE_HOLD_ORDERS = "hold_orders"
    const val TABLE_PENGELUARAN = "pengeluaran_kas"

    private const val PREFS_NAME = "qilo_pending_sync_store"
    private const val KEY_PREFIX = "pending_"

    private val lock = Any()
    private val memoryStore = mutableMapOf<String, MutableList<PendingSyncEntry>>()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    fun markPending(
        userId: String,
        table: String,
        localId: Long,
        cloudId: String = "",
        updatedAt: Long = System.currentTimeMillis(),
        unconfirmedOnServer: Boolean = false,
        needsFullRowUpsert: Boolean = true
    ) {
        val cleanUserId = userId.trim()
        val cleanTable = table.trim().lowercase()
        val cleanCloud = cloudId.trim()
        if (cleanUserId.isBlank() || cleanUserId.startsWith("local-skip") || cleanTable.isBlank()) return
        if (localId <= 0L && cleanCloud.isBlank()) return

        synchronized(lock) {
            val current = readLocked(cleanUserId).toMutableList()
            val existingIdx = current.indexOfFirst { entry ->
                matchesEntry(entry, cleanTable, localId, cleanCloud)
            }
            val existing = if (existingIdx >= 0) current[existingIdx] else null
            val merged = PendingSyncEntry(
                table = cleanTable,
                localId = if (localId > 0L) localId else (existing?.localId ?: 0L),
                cloudId = cleanCloud.ifBlank { existing?.cloudId.orEmpty() },
                updatedAt = maxOf(updatedAt.coerceAtLeast(1L), existing?.updatedAt ?: 0L),
                unconfirmedOnServer = unconfirmedOnServer || (existing?.unconfirmedOnServer == true),
                needsFullRowUpsert = needsFullRowUpsert || (existing?.needsFullRowUpsert == true)
            )
            if (existingIdx >= 0) {
                current[existingIdx] = merged
            } else {
                current.add(merged)
            }
            writeLocked(cleanUserId, current)
        }
    }

    fun markConfirmedOnServer(
        userId: String,
        table: String,
        localId: Long,
        cloudId: String = ""
    ) {
        val cleanUserId = userId.trim()
        val cleanTable = table.trim().lowercase()
        val cleanCloud = cloudId.trim()
        if (cleanUserId.isBlank() || cleanUserId.startsWith("local-skip") || cleanTable.isBlank()) return
        synchronized(lock) {
            val current = readLocked(cleanUserId).toMutableList()
            var changed = false
            for (i in current.indices) {
                val entry = current[i]
                if (matchesEntry(entry, cleanTable, localId, cleanCloud) && entry.unconfirmedOnServer) {
                    current[i] = entry.copy(unconfirmedOnServer = false)
                    changed = true
                }
            }
            if (changed) {
                writeLocked(cleanUserId, current)
            }
        }
    }

    fun clearPendingIfNotNewer(
        userId: String,
        table: String,
        localId: Long,
        pushedUpdatedAt: Long = Long.MAX_VALUE,
        cloudId: String = ""
    ) {
        val cleanUserId = userId.trim()
        val cleanTable = table.trim().lowercase()
        val cleanCloud = cloudId.trim()
        if (cleanUserId.isBlank() || cleanUserId.startsWith("local-skip") || cleanTable.isBlank()) return
        synchronized(lock) {
            val current = readLocked(cleanUserId).toMutableList()
            var changed = false
            val iter = current.listIterator()
            while (iter.hasNext()) {
                val entry = iter.next()
                if (matchesEntry(entry, cleanTable, localId, cleanCloud)) {
                    if (entry.updatedAt <= pushedUpdatedAt) {
                        iter.remove()
                        changed = true
                    } else if (entry.unconfirmedOnServer) {
                        // A newer local edit exists, but the entity row is now confirmed on server.
                        iter.set(entry.copy(unconfirmedOnServer = false))
                        changed = true
                    }
                }
            }
            if (changed) {
                writeLocked(cleanUserId, current)
            }
        }
    }

    fun removeEntry(
        userId: String,
        table: String,
        localId: Long,
        cloudId: String = ""
    ) {
        val cleanUserId = userId.trim()
        val cleanTable = table.trim().lowercase()
        val cleanCloud = cloudId.trim()
        if (cleanUserId.isBlank() || cleanTable.isBlank()) return
        synchronized(lock) {
            val current = readLocked(cleanUserId).toMutableList()
            val changed = current.removeAll { entry ->
                matchesEntry(entry, cleanTable, localId, cleanCloud)
            }
            if (changed) {
                writeLocked(cleanUserId, current)
            }
        }
    }

    fun isPending(
        userId: String,
        table: String,
        localId: Long,
        cloudId: String = ""
    ): Boolean {
        val cleanUserId = userId.trim()
        val cleanTable = table.trim().lowercase()
        val cleanCloud = cloudId.trim()
        if (cleanUserId.isBlank() || cleanUserId.startsWith("local-skip") || cleanTable.isBlank()) return false
        synchronized(lock) {
            return readLocked(cleanUserId).any { entry ->
                matchesEntry(entry, cleanTable, localId, cleanCloud)
            }
        }
    }

    fun isUnconfirmedOnServer(
        userId: String,
        table: String,
        localId: Long,
        cloudId: String = ""
    ): Boolean {
        val cleanUserId = userId.trim()
        val cleanTable = table.trim().lowercase()
        val cleanCloud = cloudId.trim()
        if (cleanUserId.isBlank() || cleanUserId.startsWith("local-skip") || cleanTable.isBlank()) return false
        synchronized(lock) {
            return readLocked(cleanUserId).any { entry ->
                matchesEntry(entry, cleanTable, localId, cleanCloud) && entry.unconfirmedOnServer
            }
        }
    }

    fun requiresFullRowUpsert(
        userId: String,
        table: String,
        localId: Long,
        cloudId: String = ""
    ): Boolean {
        val cleanUserId = userId.trim()
        val cleanTable = table.trim().lowercase()
        val cleanCloud = cloudId.trim()
        if (cleanUserId.isBlank() || cleanUserId.startsWith("local-skip") || cleanTable.isBlank()) return false
        synchronized(lock) {
            return readLocked(cleanUserId).any { entry ->
                matchesEntry(entry, cleanTable, localId, cleanCloud) &&
                    (entry.needsFullRowUpsert || entry.unconfirmedOnServer)
            }
        }
    }

    fun getPendingUpdatedAt(
        userId: String,
        table: String,
        localId: Long,
        cloudId: String = ""
    ): Long? {
        val cleanUserId = userId.trim()
        val cleanTable = table.trim().lowercase()
        val cleanCloud = cloudId.trim()
        if (cleanUserId.isBlank() || cleanUserId.startsWith("local-skip") || cleanTable.isBlank()) return null
        synchronized(lock) {
            return readLocked(cleanUserId)
                .firstOrNull { entry -> matchesEntry(entry, cleanTable, localId, cleanCloud) }
                ?.updatedAt
        }
    }

    fun getPendingEntries(userId: String, table: String? = null): List<PendingSyncEntry> {
        val cleanUserId = userId.trim()
        if (cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return emptyList()
        val cleanTable = table?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        synchronized(lock) {
            val all = readLocked(cleanUserId)
            return if (cleanTable == null) all.toList() else all.filter { it.table == cleanTable }
        }
    }

    fun hasAnyPending(userId: String): Boolean {
        val cleanUserId = userId.trim()
        if (cleanUserId.isBlank() || cleanUserId.startsWith("local-skip")) return false
        synchronized(lock) {
            return readLocked(cleanUserId).isNotEmpty()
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

    private fun matchesEntry(
        entry: PendingSyncEntry,
        table: String,
        localId: Long,
        cloudId: String
    ): Boolean {
        if (entry.table != table) return false
        if (localId > 0L && entry.localId == localId) return true
        if (cloudId.isNotBlank() && entry.cloudId.isNotBlank() && entry.cloudId.equals(cloudId, ignoreCase = true)) {
            return true
        }
        return false
    }

    private fun readLocked(userId: String): List<PendingSyncEntry> {
        memoryStore[userId]?.let { return it }
        val ctx = DeviceIdentityManager.getAppContextOrNull() ?: return emptyList()
        val raw = runCatching {
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString("$KEY_PREFIX$userId", null)
        }.getOrNull() ?: return emptyList()
        val decoded = runCatching {
            json.decodeFromString<List<PendingSyncEntry>>(raw)
        }.getOrDefault(emptyList())
        memoryStore[userId] = decoded.toMutableList()
        return decoded
    }

    private fun writeLocked(userId: String, entries: List<PendingSyncEntry>) {
        memoryStore[userId] = entries.toMutableList()
        val ctx = DeviceIdentityManager.getAppContextOrNull() ?: return
        runCatching {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            if (entries.isEmpty()) {
                prefs.remove("$KEY_PREFIX$userId")
            } else {
                prefs.putString("$KEY_PREFIX$userId", json.encodeToString(entries))
            }
            prefs.apply()
        }
    }
}
