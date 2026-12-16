package com.example.data.repository

import android.content.Context
import com.example.data.local.dao.BahanBakuDao
import com.example.data.local.dao.CheckoutLineRequest
import com.example.data.local.dao.KaryawanDao
import com.example.data.local.dao.KategoriDao
import com.example.data.local.dao.MenuDao
import com.example.data.local.dao.OpnameBahanEntry
import com.example.data.local.dao.OpnameProdukEntry
import com.example.data.local.dao.PengaturanDao
import com.example.data.local.dao.ShiftDao
import com.example.data.local.dao.TransaksiDao
import com.example.data.local.entity.AddOn
import com.example.data.local.entity.AddOnWithResep
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.HoldOrder
import com.example.data.local.entity.HoldOrderItemDraft
import com.example.data.local.entity.Karyawan
import com.example.data.local.entity.Kategori
import com.example.data.local.entity.LogStok
import com.example.data.local.entity.LogWaste
import com.example.data.local.entity.Menu
import com.example.data.local.entity.MenuAddOnCrossRef
import com.example.data.local.entity.MenuWithResep
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.PotonganBahanItem
import com.example.data.local.entity.ResepAddOn
import com.example.data.local.entity.ResepMenu
import com.example.data.local.entity.DetailTransaksi
import com.example.data.local.entity.ShiftKasir
import com.example.data.local.entity.ShiftLiveSummary
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.local.entity.effectiveQris
import com.example.data.local.entity.effectiveTunai
import com.example.data.local.entity.hasOwnerPin
import com.example.data.local.entity.resolvedNamaPemilik
import com.example.data.remote.AddOnSyncDto
import com.example.data.remote.BahanBakuSyncDto
import com.example.data.remote.HoldOrderSyncDto
import com.example.data.remote.KaryawanSyncDto
import com.example.data.remote.KategoriSyncDto
import com.example.data.remote.LogStokSyncDto
import com.example.data.remote.MenuAddOnCrossRefSyncDto
import com.example.data.remote.MenuSyncDto
import com.example.data.remote.PendingSyncStore
import com.example.data.remote.PengeluaranKasSyncDto
import com.example.data.remote.ProfileReadDto
import com.example.data.remote.ResepAddOnSyncDto
import com.example.data.remote.ResepMenuSyncDto
import com.example.data.remote.ShiftKasirSyncDto
import com.example.data.remote.SupabaseManager
import com.example.data.remote.SyncDeleteTombstone
import com.example.data.remote.SyncDeleteTombstoneStore
import com.example.data.remote.TransaksiSyncDto
import com.example.data.remote.WasteLogSyncDto
import com.example.util.DeviceIdentityManager
import com.example.util.StartupCrashLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.roundToLong

data class CloudFetchStatus(
    val profileSucceeded: Boolean = false,
    val karyawanSucceeded: Boolean = false,
    val kategoriSucceeded: Boolean = false,
    val bahanSucceeded: Boolean = false,
    val menusSucceeded: Boolean = false,
    val addOnsSucceeded: Boolean = false,
    val resepMenuSucceeded: Boolean = false,
    val resepAddOnSucceeded: Boolean = false,
    val menuAddOnRefsSucceeded: Boolean = false,
    val wasteLogsSucceeded: Boolean = false,
    val logStokSucceeded: Boolean = false,
    val shiftsSucceeded: Boolean = false,
    val holdOrdersSucceeded: Boolean = false,
    val pengeluaranKasSucceeded: Boolean = false,
    val transaksiSucceeded: Boolean = false
)

class PosRepository(
    private val bahanBakuDao: BahanBakuDao,
    private val menuDao: MenuDao,
    private val transaksiDao: TransaksiDao,
    private val kategoriDao: KategoriDao,
    private val pengaturanDao: PengaturanDao,
    private val karyawanDao: KaryawanDao,
    private val shiftDao: ShiftDao,
    private val resetAllDatabaseAction: suspend () -> Unit = {},
    private val clearForAccountSwitchAction: (suspend () -> Unit)? = null,
    val deviceId: String = DeviceIdentityManager.getOrCreateDeviceId(),
    private val connectivityCheck: (() -> Boolean)? = null
) {
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val checkoutSyncMutex = Mutex()
    private val backgroundSyncJobs = ConcurrentHashMap.newKeySet<Job>()
    private val pendingMenuPushUpdatedAt = ConcurrentHashMap<Long, Long>()
    private val inFlightMenuUploads = ConcurrentHashMap<Long, AtomicInteger>()
    private val inFlightBahanUploads = ConcurrentHashMap<Long, AtomicInteger>()
    private val activeSyncCounter = AtomicInteger(0)
    private val _isSyncingCloud = MutableStateFlow(false)
    val isSyncingCloudFlow: StateFlow<Boolean> = _isSyncingCloud.asStateFlow()

    @Volatile
    internal var lastBackgroundSyncJobForTest: Job? = null

    @Volatile
    internal var lastBackgroundCheckoutWarningForTest: String? = null

    internal suspend fun awaitBackgroundSyncForTest() {
        while (true) {
            val pendingJobs = backgroundSyncJobs.toList().filter { it.isActive }
            val latest = lastBackgroundSyncJobForTest
            if (pendingJobs.isEmpty() && (latest == null || !latest.isActive)) break
            pendingJobs.forEach { it.join() }
            latest?.join()
        }
    }

    private suspend fun <T> withSyncTracking(block: suspend () -> T): T {
        if (activeSyncCounter.incrementAndGet() > 0) {
            _isSyncingCloud.value = true
        }
        return try {
            block()
        } finally {
            if (activeSyncCounter.decrementAndGet() <= 0) {
                activeSyncCounter.set(0)
                _isSyncingCloud.value = false
            }
        }
    }

    @Volatile
    private var suppressStartupSyncUntilMs: Long = 0L

    @Volatile
    internal var menuAvailabilityPushOverrideForTest: (suspend (userId: String, menu: Menu) -> Boolean)? = null

    @Volatile
    internal var checkoutPushOverrideForTest: (
        suspend (
            userId: String,
            twd: TransaksiWithDetails,
            updatedBahan: List<BahanBaku>,
            updatedMenus: List<Menu>,
            bahanDeltas: Map<Long, Double>,
            menuDeltas: Map<Long, Double>
        ) -> Result<Unit>
    )? = null

    @Volatile
    internal var holdDeleteOverrideForTest: (suspend (userId: String, holdOrder: HoldOrder) -> Result<Unit>)? = null

    @Volatile
    internal var shiftPushOverrideForTest: (suspend (userId: String, shift: ShiftKasir) -> Result<Unit>)? = null

    @Volatile
    internal var pendingFlushOverrideForTest: (suspend (userId: String) -> Result<Int>)? = null

    @Volatile
    internal var isOnlineOverrideForTest: (() -> Boolean)? = null

    fun isDeviceOnline(): Boolean =
        isOnlineOverrideForTest?.invoke() ?: connectivityCheck?.invoke() ?: true

    fun beginMenuUpload(menuId: Long) {
        if (menuId <= 0L) return
        inFlightMenuUploads.computeIfAbsent(menuId) { AtomicInteger(0) }.incrementAndGet()
    }

    fun endMenuUpload(menuId: Long) {
        if (menuId <= 0L) return
        val counter = inFlightMenuUploads[menuId] ?: return
        if (counter.decrementAndGet() <= 0) {
            inFlightMenuUploads.remove(menuId, counter)
        }
    }

    fun isMenuUploading(menuId: Long): Boolean {
        if (menuId <= 0L) return false
        return (inFlightMenuUploads[menuId]?.get() ?: 0) > 0
    }

    fun beginBahanUpload(bahanId: Long) {
        if (bahanId <= 0L) return
        inFlightBahanUploads.computeIfAbsent(bahanId) { AtomicInteger(0) }.incrementAndGet()
    }

    fun endBahanUpload(bahanId: Long) {
        if (bahanId <= 0L) return
        val counter = inFlightBahanUploads[bahanId] ?: return
        if (counter.decrementAndGet() <= 0) {
            inFlightBahanUploads.remove(bahanId, counter)
        }
    }

    fun isBahanUploading(bahanId: Long): Boolean {
        if (bahanId <= 0L) return false
        return (inFlightBahanUploads[bahanId]?.get() ?: 0) > 0
    }

    @Volatile
    private var cachedCloudUserId: String = ""

    @Volatile
    private var lastCloudUserIdMemory: String = ""

    private fun isCloudLinkedUserId(userId: String): Boolean {
        val clean = userId.trim()
        return clean.isNotBlank() && !clean.startsWith("local-skip")
    }

    private fun resolveCloudUserId(explicitUserId: String = ""): String {
        val clean = explicitUserId.trim()
        return if (isCloudLinkedUserId(clean)) clean else cachedCloudUserId
    }

    private fun updateCachedCloudUserId(userId: String) {
        val clean = userId.trim()
        cachedCloudUserId = if (isCloudLinkedUserId(clean)) clean else ""
    }

    private fun persistLastCloudUserId(userId: String) {
        val clean = userId.trim()
        val resolved = if (isCloudLinkedUserId(clean)) clean else ""
        lastCloudUserIdMemory = resolved
        val ctx = DeviceIdentityManager.getAppContextOrNull() ?: return
        runCatching {
            val prefs = ctx.getSharedPreferences(LAST_CLOUD_USER_PREFS, Context.MODE_PRIVATE).edit()
            if (resolved.isBlank()) {
                prefs.remove(KEY_LAST_CLOUD_USER_ID)
            } else {
                prefs.putString(KEY_LAST_CLOUD_USER_ID, resolved)
            }
            prefs.apply()
        }
    }

    private fun readLastCloudUserId(): String {
        if (lastCloudUserIdMemory.isNotBlank()) return lastCloudUserIdMemory
        val ctx = DeviceIdentityManager.getAppContextOrNull() ?: return ""
        val persisted = runCatching {
            ctx.getSharedPreferences(LAST_CLOUD_USER_PREFS, Context.MODE_PRIVATE)
                .getString(KEY_LAST_CLOUD_USER_ID, "")
                .orEmpty()
                .trim()
        }.getOrDefault("")
        if (persisted.isNotBlank()) {
            lastCloudUserIdMemory = persisted
        }
        return persisted
    }

    companion object {
        private const val LAST_CLOUD_USER_PREFS = "qilo_last_cloud_account"
        private const val KEY_LAST_CLOUD_USER_ID = "last_cloud_user_id"
    }

    fun markMenuPendingPush(
        menuId: Long,
        updatedAt: Long,
        unconfirmedOnServer: Boolean = false,
        userId: String = "",
        cloudId: String = "",
        needsFullRowUpsert: Boolean = true
    ) {
        if (menuId <= 0L) return
        val safeUpdatedAt = updatedAt.coerceAtLeast(1L)
        pendingMenuPushUpdatedAt[menuId] = maxOf(safeUpdatedAt, pendingMenuPushUpdatedAt[menuId] ?: 0L)
        val resolvedUid = resolveCloudUserId(userId)
        if (isCloudLinkedUserId(resolvedUid)) {
            PendingSyncStore.markPending(
                userId = resolvedUid,
                table = PendingSyncStore.TABLE_MENUS,
                localId = menuId,
                cloudId = cloudId,
                updatedAt = safeUpdatedAt,
                unconfirmedOnServer = unconfirmedOnServer,
                needsFullRowUpsert = needsFullRowUpsert
            )
        }
    }

    fun clearMenuPendingPush(
        menuId: Long,
        pushedUpdatedAt: Long = Long.MAX_VALUE,
        userId: String = ""
    ) {
        if (menuId <= 0L) return
        val current = pendingMenuPushUpdatedAt[menuId]
        if (current != null && current <= pushedUpdatedAt) {
            pendingMenuPushUpdatedAt.remove(menuId, current)
        }
        val resolvedUid = resolveCloudUserId(userId)
        if (isCloudLinkedUserId(resolvedUid)) {
            PendingSyncStore.clearPendingIfNotNewer(
                userId = resolvedUid,
                table = PendingSyncStore.TABLE_MENUS,
                localId = menuId,
                pushedUpdatedAt = pushedUpdatedAt
            )
        }
    }

    fun isMenuPendingPush(menuId: Long, userId: String = ""): Boolean {
        if (menuId <= 0L) return false
        if (pendingMenuPushUpdatedAt.containsKey(menuId)) return true
        val resolvedUid = resolveCloudUserId(userId)
        return isCloudLinkedUserId(resolvedUid) && PendingSyncStore.isPending(
            userId = resolvedUid,
            table = PendingSyncStore.TABLE_MENUS,
            localId = menuId
        )
    }

    fun markBahanPendingPush(
        bahanId: Long,
        updatedAt: Long,
        unconfirmedOnServer: Boolean = false,
        userId: String = "",
        needsFullRowUpsert: Boolean = true
    ) {
        if (bahanId <= 0L) return
        val resolvedUid = resolveCloudUserId(userId)
        if (isCloudLinkedUserId(resolvedUid)) {
            PendingSyncStore.markPending(
                userId = resolvedUid,
                table = PendingSyncStore.TABLE_BAHAN,
                localId = bahanId,
                updatedAt = updatedAt.coerceAtLeast(1L),
                unconfirmedOnServer = unconfirmedOnServer,
                needsFullRowUpsert = needsFullRowUpsert
            )
        }
    }

    fun clearBahanPendingPush(
        bahanId: Long,
        pushedUpdatedAt: Long = Long.MAX_VALUE,
        userId: String = ""
    ) {
        if (bahanId <= 0L) return
        val resolvedUid = resolveCloudUserId(userId)
        if (isCloudLinkedUserId(resolvedUid)) {
            PendingSyncStore.clearPendingIfNotNewer(
                userId = resolvedUid,
                table = PendingSyncStore.TABLE_BAHAN,
                localId = bahanId,
                pushedUpdatedAt = pushedUpdatedAt
            )
        }
    }

    fun isBahanPendingPush(bahanId: Long, userId: String = ""): Boolean {
        if (bahanId <= 0L) return false
        val resolvedUid = resolveCloudUserId(userId)
        return isCloudLinkedUserId(resolvedUid) && PendingSyncStore.isPending(
            userId = resolvedUid,
            table = PendingSyncStore.TABLE_BAHAN,
            localId = bahanId
        )
    }

    suspend fun updateMenuCloudId(menuId: Long, cloudId: String) {
        val cleanCloud = cloudId.trim()
        if (menuId <= 0L || cleanCloud.isBlank()) return
        val existing = menuDao.getMenuById(menuId) ?: return
        if (!existing.cloudId.equals(cleanCloud, ignoreCase = false)) {
            menuDao.updateMenuCloudId(menuId, cleanCloud)
        }
    }

    private fun isAutoSyncEligible(pengaturan: PengaturanToko): Boolean {
        return pengaturan.userId.isNotBlank() &&
            !pengaturan.userId.startsWith("local-skip") &&
            pengaturan.autoSyncEnabled &&
            SupabaseManager.isConfigured() &&
            isDeviceOnline()
    }

    private fun activeCashierName(pengaturan: PengaturanToko): String {
        return if (pengaturan.activeRole == "KARYAWAN" && pengaturan.hasOwnerPin()) {
            pengaturan.activeKaryawanNama.trim().ifBlank { "Karyawan" }
        } else {
            pengaturan.resolvedNamaPemilik()
        }
    }

    private fun triggerBahanStockSync(bahanList: List<BahanBaku>) {
        if (bahanList.isEmpty()) return
        syncScope.launch {
            val pengaturan = getPengaturanOnce()
            if (isAutoSyncEligible(pengaturan)) {
                SupabaseManager.pushBahanStock(pengaturan.userId, bahanList, repository = this@PosRepository)
            }
        }
    }

    private fun triggerMenuStockSync(menuList: List<Menu>) {
        if (menuList.isEmpty()) return
        syncScope.launch {
            val pengaturan = getPengaturanOnce()
            if (isAutoSyncEligible(pengaturan)) {
                SupabaseManager.pushMenuStock(pengaturan.userId, menuList, this@PosRepository)
            }
        }
    }

    // Bahan Baku
    val allBahan: Flow<List<BahanBaku>> = bahanBakuDao.getAllBahan()
    val allLogWaste: Flow<List<LogWaste>> = bahanBakuDao.getAllLogWaste()
    val allLogStok: Flow<List<LogStok>> = bahanBakuDao.getAllLogStok()

    fun getLogWasteByPeriod(startTime: Long, endTime: Long): Flow<List<LogWaste>> =
        bahanBakuDao.getLogWasteByPeriod(startTime, endTime)

    fun getLogStokByPeriod(startTime: Long, endTime: Long): Flow<List<LogStok>> =
        bahanBakuDao.getLogStokByPeriod(startTime, endTime)

    suspend fun tambahAtauRestockBahan(
        nama: String,
        satuan: String,
        jumlahStok: Double,
        totalHargaBeli: Double,
        batasMinimum: Double? = null,
        pakaiKemasan: Boolean = false,
        namaKemasan: String = "Kemasan",
        isiPerKemasan: Double = 1.0,
        qtyKemasan: Double? = null,
        catatan: String? = null,
        kategori: String = com.example.data.local.entity.BahanKategori.DEFAULT
    ): BahanBaku {
        val existedBefore = bahanBakuDao.getBahanByNamaIgnoreCase(nama.trim()) != null
        val savedBahan = bahanBakuDao.tambahAtauRestockBahan(
            nama = nama,
            satuan = com.example.data.local.entity.BahanSatuan.normalize(satuan),
            jumlahStokBaru = jumlahStok,
            totalHargaBeliBaru = totalHargaBeli,
            batasMinimum = batasMinimum,
            pakaiKemasan = pakaiKemasan,
            namaKemasan = namaKemasan,
            isiPerKemasan = isiPerKemasan,
            qtyKemasan = qtyKemasan,
            catatan = catatan,
            kategori = kategori
        )
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            SyncDeleteTombstoneStore.clearMatchingForRecreatedEntity(
                userId = pengaturan.userId,
                table = "bahan_baku",
                localId = savedBahan.id,
                nameKey = savedBahan.nama
            )
            markBahanPendingPush(
                bahanId = savedBahan.id,
                updatedAt = savedBahan.updatedAt,
                unconfirmedOnServer = !existedBefore,
                userId = pengaturan.userId
            )
        }
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.pushBahanStock(pengaturan.userId, listOf(savedBahan), repository = this@PosRepository)
                val newLogs = bahanBakuDao.getLogStokSinceOnce(savedBahan.updatedAt)
                    .filter { it.itemId == savedBahan.id && !it.kategoriItem.contains("Produk", ignoreCase = true) }
                if (newLogs.isNotEmpty()) {
                    SupabaseManager.pushLogStok(pengaturan.userId, newLogs)
                }
            }
        }
        return savedBahan
    }

    suspend fun restockBahanById(
        bahanId: Long,
        jumlahTambah: Double,
        totalHargaBeli: Double,
        batasMinimum: Double? = null,
        pakaiKemasanInput: Boolean? = null,
        namaKemasanInput: String? = null,
        isiPerKemasanInput: Double? = null,
        qtyKemasan: Double? = null,
        catatan: String? = null
    ): BahanBaku {
        val updatedBahan = bahanBakuDao.restockById(
            bahanId = bahanId,
            jumlahTambah = jumlahTambah,
            totalHargaBeliBaru = totalHargaBeli,
            batasMinimum = batasMinimum,
            pakaiKemasanInput = pakaiKemasanInput,
            namaKemasanInput = namaKemasanInput,
            isiPerKemasanInput = isiPerKemasanInput,
            qtyKemasan = qtyKemasan,
            catatan = catatan
        )
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            markBahanPendingPush(
                bahanId = updatedBahan.id,
                updatedAt = updatedBahan.updatedAt,
                unconfirmedOnServer = false,
                userId = pengaturan.userId,
                needsFullRowUpsert = true
            )
        }
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.pushBahanStock(pengaturan.userId, listOf(updatedBahan), repository = this@PosRepository)
                val newLogs = bahanBakuDao.getLogStokSinceOnce(updatedBahan.updatedAt)
                    .filter { it.itemId == updatedBahan.id && !it.kategoriItem.contains("Produk", ignoreCase = true) }
                if (newLogs.isNotEmpty()) {
                    SupabaseManager.pushLogStok(pengaturan.userId, newLogs)
                }
            }
        }
        return updatedBahan
    }

    suspend fun catatWasteBahan(
        bahanId: Long,
        jumlahRusak: Double,
        alasan: String
    ): LogWaste {
        val log = bahanBakuDao.catatWasteBahan(bahanId, jumlahRusak, alasan)
        val updatedBahan = bahanBakuDao.getBahanById(bahanId)
        val pengaturan = getPengaturanOnce()
        if (updatedBahan != null && isCloudLinkedUserId(pengaturan.userId)) {
            markBahanPendingPush(
                bahanId = updatedBahan.id,
                updatedAt = updatedBahan.updatedAt,
                unconfirmedOnServer = false,
                userId = pengaturan.userId,
                needsFullRowUpsert = true
            )
        }
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                updatedBahan?.let {
                    SupabaseManager.pushBahanStock(pengaturan.userId, listOf(it), repository = this@PosRepository)
                }
                SupabaseManager.pushWasteLog(
                    userId = pengaturan.userId,
                    logWaste = log,
                    tipeItem = "Bahan Baku",
                    namaKasir = activeCashierName(pengaturan)
                )
            }
        }
        return log
    }

    suspend fun deleteBahan(bahan: BahanBaku) {
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            PendingSyncStore.removeEntry(pengaturan.userId, PendingSyncStore.TABLE_BAHAN, bahan.id)
            SyncDeleteTombstoneStore.addTombstone(
                userId = pengaturan.userId,
                tombstone = SyncDeleteTombstone(
                    table = "bahan_baku",
                    localId = bahan.id,
                    nameKey = bahan.nama.trim()
                )
            )
        }
        bahanBakuDao.deleteBahan(bahan)
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.deleteRemoteBahan(pengaturan.userId, bahan.id, bahan.nama)
            }
        }
    }

    suspend fun updateBahan(bahan: BahanBaku) {
        val updated = bahan.copy(
            satuan = com.example.data.local.entity.BahanSatuan.normalize(bahan.satuan),
            kategori = com.example.data.local.entity.BahanKategori.normalize(bahan.kategori),
            updatedAt = System.currentTimeMillis()
        )
        bahanBakuDao.updateBahan(updated)
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            markBahanPendingPush(
                bahanId = updated.id,
                updatedAt = updated.updatedAt,
                unconfirmedOnServer = false,
                userId = pengaturan.userId
            )
        }
        triggerBahanStockSync(listOf(updated))
    }

    // Kategori Menu
    val allKategori: Flow<List<Kategori>> = kategoriDao.getAllKategori()

    suspend fun addKategori(nama: String): Long =
        kategoriDao.addKategori(nama).also { newId ->
            val pengaturan = getPengaturanOnce()
            val savedKat = kategoriDao.getAllKategoriOnce().firstOrNull { it.id == newId }
            if (isCloudLinkedUserId(pengaturan.userId)) {
                SyncDeleteTombstoneStore.clearMatchingForRecreatedEntity(
                    userId = pengaturan.userId,
                    table = "kategori",
                    localId = newId,
                    nameKey = nama.trim()
                )
                PendingSyncStore.markPending(
                    userId = pengaturan.userId,
                    table = PendingSyncStore.TABLE_KATEGORI,
                    localId = newId,
                    updatedAt = savedKat?.updatedAt ?: System.currentTimeMillis(),
                    unconfirmedOnServer = true
                )
            }
            if (isAutoSyncEligible(pengaturan) && savedKat != null) {
                syncScope.launch {
                    SupabaseManager.pushKategori(pengaturan.userId, listOf(savedKat))
                }
            }
        }

    suspend fun renameKategori(kategori: Kategori, newName: String) {
        val cleanNew = newName.trim()
        val oldName = kategori.nama.trim()
        kategoriDao.renameKategori(kategori, newName)
        val pengaturan = getPengaturanOnce()
        val now = System.currentTimeMillis()
        val affectedMenus = if (cleanNew.isNotBlank()) {
            menuDao.getAllMenusOnce().filter { it.kategori.trim().equals(cleanNew, ignoreCase = true) }
        } else emptyList()
        if (cleanNew.isNotBlank() && isCloudLinkedUserId(pengaturan.userId)) {
            SyncDeleteTombstoneStore.clearMatchingForRecreatedEntity(
                userId = pengaturan.userId,
                table = "kategori",
                localId = kategori.id,
                nameKey = cleanNew
            )
            PendingSyncStore.markPending(
                userId = pengaturan.userId,
                table = PendingSyncStore.TABLE_KATEGORI,
                localId = kategori.id,
                updatedAt = now,
                unconfirmedOnServer = false
            )
            affectedMenus.forEach { menu ->
                markMenuPendingPush(
                    menuId = menu.id,
                    updatedAt = menu.updatedAt.coerceAtLeast(now),
                    unconfirmedOnServer = false,
                    userId = pengaturan.userId,
                    cloudId = menu.cloudId
                )
            }
        }
        if (cleanNew.isNotBlank() &&
            !oldName.equals(cleanNew, ignoreCase = false) &&
            isAutoSyncEligible(pengaturan)
        ) {
            syncScope.launch {
                val renamedOk = SupabaseManager.renameRemoteKategori(
                    userId = pengaturan.userId,
                    oldName = oldName,
                    newName = cleanNew,
                    kategori = kategori.copy(nama = cleanNew, updatedAt = now),
                    affectedMenus = affectedMenus,
                    repository = this@PosRepository
                )
                if (renamedOk) {
                    PendingSyncStore.clearPendingIfNotNewer(
                        userId = pengaturan.userId,
                        table = PendingSyncStore.TABLE_KATEGORI,
                        localId = kategori.id,
                        pushedUpdatedAt = now
                    )
                    affectedMenus.forEach { menu ->
                        clearMenuPendingPush(menu.id, menu.updatedAt.coerceAtLeast(now), pengaturan.userId)
                    }
                }
            }
        }
    }

    suspend fun deleteKategori(kategori: Kategori) {
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            PendingSyncStore.removeEntry(pengaturan.userId, PendingSyncStore.TABLE_KATEGORI, kategori.id)
            SyncDeleteTombstoneStore.addTombstone(
                userId = pengaturan.userId,
                tombstone = SyncDeleteTombstone(
                    table = "kategori",
                    localId = kategori.id,
                    nameKey = kategori.nama.trim()
                )
            )
        }
        kategoriDao.deleteKategori(kategori)
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.deleteRemoteKategori(pengaturan.userId, kategori.nama, kategori.id)
            }
        }
    }

    suspend fun swapKategoriUrutan(first: Kategori, second: Kategori) {
        kategoriDao.swapUrutan(first, second)
        val pengaturan = getPengaturanOnce()
        val updatedList = kategoriDao.getAllKategoriOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            updatedList.filter { it.id == first.id || it.id == second.id }.forEach { kat ->
                PendingSyncStore.markPending(
                    userId = pengaturan.userId,
                    table = PendingSyncStore.TABLE_KATEGORI,
                    localId = kat.id,
                    updatedAt = kat.updatedAt.coerceAtLeast(System.currentTimeMillis())
                )
            }
        }
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.pushKategori(pengaturan.userId, updatedList)
            }
        }
    }

    suspend fun countMenusByKategori(namaKategori: String): Int =
        kategoriDao.countMenusByKategori(namaKategori)

    // Pengaturan Toko & Struk
    val pengaturanToko: Flow<PengaturanToko> = pengaturanDao.observePengaturan()
        .map { it ?: PengaturanToko() }

    suspend fun getPengaturanOnce(): PengaturanToko =
        (pengaturanDao.getPengaturanOnce() ?: PengaturanToko()).also {
            updateCachedCloudUserId(it.userId)
            if (isCloudLinkedUserId(it.userId)) {
                persistLastCloudUserId(it.userId)
            }
        }

    suspend fun savePengaturan(pengaturan: PengaturanToko) {
        updateCachedCloudUserId(pengaturan.userId)
        if (isCloudLinkedUserId(pengaturan.userId)) {
            persistLastCloudUserId(pengaturan.userId)
        }
        pengaturanDao.upsertPengaturan(pengaturan.copy(id = 1))
    }

    suspend fun saveUserPengaturan(pengaturan: PengaturanToko) {
        val updated = pengaturan.copy(id = 1, updatedAt = System.currentTimeMillis())
        savePengaturan(updated)
        if (isCloudLinkedUserId(updated.userId)) {
            PendingSyncStore.markPending(
                userId = updated.userId,
                table = PendingSyncStore.TABLE_PROFILES,
                localId = 1L,
                cloudId = updated.userId,
                updatedAt = updated.updatedAt
            )
        }
        if (isAutoSyncEligible(updated)) {
            syncScope.launch {
                SupabaseManager.pushProfile(updated.userId, updated)
            }
        }
    }

    suspend fun saveAuthSession(
        userId: String,
        email: String,
        username: String? = null,
        namaToko: String? = null
    ) {
        val current = getPengaturanOnce()
        val cleanStore = namaToko?.trim().orEmpty()
        val cleanUsername = username?.trim()?.lowercase().orEmpty()
        savePengaturan(
            current.copy(
                userId = userId.trim(),
                userEmail = email.trim(),
                username = if (cleanUsername.isNotBlank()) cleanUsername else current.username,
                namaToko = if (cleanStore.isNotBlank()) cleanStore else current.namaToko,
                updatedAt = if (cleanStore.isNotBlank()) System.currentTimeMillis() else current.updatedAt
            )
        )
    }

    suspend fun updateLastSyncTime(timeMillis: Long) {
        val current = getPengaturanOnce()
        savePengaturan(current.copy(lastSyncTime = timeMillis))
    }

    suspend fun updateLocalUserEmail(newEmail: String) {
        val cleanEmail = newEmail.trim()
        if (cleanEmail.isBlank()) return
        val current = getPengaturanOnce()
        if (!current.userEmail.equals(cleanEmail, ignoreCase = true)) {
            savePengaturan(current.copy(userEmail = cleanEmail))
        }
    }

    suspend fun updateLocalUsername(newUsername: String) {
        val cleanUsername = newUsername.trim().lowercase()
        if (cleanUsername.isBlank()) return
        val current = getPengaturanOnce()
        if (current.username != cleanUsername) {
            savePengaturan(
                current.copy(
                    username = cleanUsername,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun syncAuthEmailIfChanged(
        context: Context? = null,
        refreshFromServer: Boolean = false
    ): String? {
        val current = getPengaturanOnce()
        if (current.userId.isBlank() || current.userId.startsWith("local-skip")) {
            return null
        }
        val updatedEmail = SupabaseManager.syncAuthenticatedEmailIfChanged(
            userId = current.userId,
            currentProfileEmail = current.userEmail,
            username = current.username,
            context = context,
            refreshFromServer = refreshFromServer
        )
        if (!updatedEmail.isNullOrBlank()) {
            updateLocalUserEmail(updatedEmail)
        }
        return updatedEmail
    }

    suspend fun syncCloudNow(): Result<Long> = withContext(syncScope.coroutineContext) {
        withSyncTracking {
            val current = getPengaturanOnce()
            if (current.userId.startsWith("local-skip")) {
                return@withSyncTracking Result.failure(
                    IllegalStateException("Mode Skip Login lokal tidak terhubung ke cloud. Login dengan akun email untuk sinkronisasi.")
                )
            }
            runCatching { syncAuthEmailIfChanged(refreshFromServer = true) }
            SupabaseManager.syncAllData(this@PosRepository)
        }
    }

    suspend fun syncHoldOrdersOnly(): Result<Unit> = withContext(Dispatchers.IO) {
        val current = getPengaturanOnce()
        if (current.userId.isBlank() ||
            current.userId.startsWith("local-skip") ||
            !SupabaseManager.isConfigured() ||
            !isDeviceOnline()
        ) {
            return@withContext Result.success(Unit)
        }
        SupabaseManager.syncHoldOrdersOnly(this@PosRepository, userIdOverride = current.userId)
    }

    suspend fun refreshHoldOrdersOnly(): Result<Unit> = syncHoldOrdersOnly()

    suspend fun syncOnAppOpenIfAuthenticated(): Result<Long>? {
        if (System.currentTimeMillis() < suppressStartupSyncUntilMs) {
            return null
        }
        val current = getPengaturanOnce()
        if (current.userId.isBlank() ||
            current.userId.startsWith("local-skip") ||
            !current.autoSyncEnabled ||
            !SupabaseManager.isConfigured() ||
            !isDeviceOnline()
        ) {
            return null
        }
        runCatching { syncAuthEmailIfChanged(refreshFromServer = true) }
        return syncCloudNow()
    }

    suspend fun flushPendingTransactionsIfEligible(): Result<Int>? = withContext(syncScope.coroutineContext) {
        val current = getPengaturanOnce()
        if (!isAutoSyncEligible(current)) return@withContext null
        val unsyncedCount = transaksiDao.getUnsyncedTransaksiOnce().size
        val hasPendingMasterOrOps = PendingSyncStore.hasAnyPending(current.userId) ||
            pendingMenuPushUpdatedAt.isNotEmpty() ||
            SyncDeleteTombstoneStore.getTombstones(current.userId).isNotEmpty()
        if (unsyncedCount == 0 && !hasPendingMasterOrOps) {
            return@withContext Result.success(0)
        }
        withSyncTracking {
            pendingFlushOverrideForTest?.let { override ->
                return@withSyncTracking override.invoke(current.userId)
            }
            SupabaseManager.syncAllData(this@PosRepository, userIdOverride = current.userId)
                .map { unsyncedCount }
        }
    }

    suspend fun pullCloudOnLoginIfEmpty(userId: String): Result<Long> =
        withContext(syncScope.coroutineContext) {
            withSyncTracking {
                val menus = menuDao.getAllMenusOnce()
                val transaksi = transaksiDao.getAllTransaksiWithDetailsOnce()
                val isEffectivelyEmpty = transaksi.isEmpty() &&
                    (menus.isEmpty() || menus.all { it.nama.startsWith("Dummy ", ignoreCase = true) })
                if (isEffectivelyEmpty) {
                    SupabaseManager.pullAllDataOnFreshLogin(this@PosRepository, userId)
                } else {
                    SupabaseManager.syncAllData(this@PosRepository, userIdOverride = userId)
                }
            }
        }

    suspend fun completeCloudLogin(
        userId: String,
        email: String,
        username: String = ""
    ): Result<Long> = withContext(syncScope.coroutineContext) {
        suppressStartupSyncUntilMs = System.currentTimeMillis() + 60_000L
        try {
            val cleanUserId = userId.trim()
            val current = getPengaturanOnce()
            val prevTrackedUserId = readLastCloudUserId().ifBlank { current.userId.trim() }
            val isSwitchingFromDifferentUser = (prevTrackedUserId.isNotBlank() &&
                !prevTrackedUserId.equals(cleanUserId, ignoreCase = true)) ||
                current.userId.startsWith("local-skip")
            if (isSwitchingFromDifferentUser) {
                clearLocalDataForAccountSwitch(prevTrackedUserId)
            }
            val syncResult = pullCloudOnLoginIfEmpty(cleanUserId)
            saveAuthSession(userId = cleanUserId, email = email, username = username)
            syncResult
        } finally {
            suppressStartupSyncUntilMs = System.currentTimeMillis() + 5_000L
        }
    }

    suspend fun completeCloudRegister(
        userId: String,
        email: String,
        namaToko: String,
        username: String = ""
    ): Result<Long> = withContext(syncScope.coroutineContext) {
        suppressStartupSyncUntilMs = System.currentTimeMillis() + 60_000L
        try {
            val cleanUserId = userId.trim()
            val current = getPengaturanOnce()
            val prevTrackedUserId = readLastCloudUserId().ifBlank { current.userId.trim() }
            val isSwitchingFromDifferentUser = (prevTrackedUserId.isNotBlank() &&
                !prevTrackedUserId.equals(cleanUserId, ignoreCase = true)) ||
                current.userId.startsWith("local-skip")
            if (isSwitchingFromDifferentUser) {
                clearLocalDataForAccountSwitch(prevTrackedUserId)
            }
            saveAuthSession(userId = cleanUserId, email = email, username = username, namaToko = namaToko)
            val hasActiveSession = SupabaseManager.ensureActiveSessionReady(cleanUserId)
            if (!hasActiveSession) {
                return@withContext Result.failure(
                    IllegalStateException("Sesi akun belum aktif. Periksa konfirmasi email lalu masuk kembali.")
                )
            }
            SupabaseManager.syncAllData(this@PosRepository, userIdOverride = cleanUserId)
        } finally {
            suppressStartupSyncUntilMs = System.currentTimeMillis() + 5_000L
        }
    }

    private suspend fun clearLocalBusinessDataDirectly() {
        val previousPengaturan = pengaturanDao.getPengaturanOnce()
        val cleanPengaturan = if (previousPengaturan != null) {
            PengaturanToko(
                defaultPrinterName = previousPengaturan.defaultPrinterName,
                defaultPrinterAddress = previousPengaturan.defaultPrinterAddress,
                kitchenPrinterName = previousPengaturan.kitchenPrinterName,
                kitchenPrinterAddress = previousPengaturan.kitchenPrinterAddress,
                autoPrintStruk = previousPengaturan.autoPrintStruk,
                jumlahSalinanStruk = previousPengaturan.jumlahSalinanStruk,
                autoPrintTiketDapur = previousPengaturan.autoPrintTiketDapur,
                defaultKasirGrid = previousPengaturan.defaultKasirGrid,
                notifStokMenipis = previousPengaturan.notifStokMenipis,
                persenStokMenipis = previousPengaturan.persenStokMenipis,
                themeMode = previousPengaturan.themeMode,
                accentTheme = previousPengaturan.accentTheme,
                backupFolderUri = previousPengaturan.backupFolderUri,
                backupFolderLabel = previousPengaturan.backupFolderLabel,
                userId = "",
                userEmail = "",
                username = "",
                lastSyncTime = 0L,
                updatedAt = 0L
            )
        } else {
            PengaturanToko(updatedAt = 0L)
        }
        transaksiDao.clearAllTransaksiData()
        shiftDao.deleteAllShifts()
        menuDao.deleteAllMenuAddOnRefs()
        menuDao.deleteAllResepMenu()
        menuDao.deleteAllResepAddOn()
        menuDao.deleteAllMenus()
        menuDao.deleteAllAddOns()
        bahanBakuDao.deleteAllBahan()
        kategoriDao.deleteAllKategori()
        karyawanDao.deleteAllKaryawan()
        pengaturanDao.upsertPengaturan(cleanPengaturan)
        kategoriDao.insertKategori(Kategori(nama = "Kopi", urutan = 0, updatedAt = 0L))
        kategoriDao.insertKategori(Kategori(nama = "Non-Kopi", urutan = 1, updatedAt = 0L))
        kategoriDao.insertKategori(Kategori(nama = "Makanan", urutan = 2, updatedAt = 0L))
    }

    suspend fun clearLocalDataForAccountSwitch(previousUserId: String = "") {
        SupabaseManager.stopStockRealtimeSubscription()
        val callerJob = kotlin.coroutines.coroutineContext[Job]
        syncScope.coroutineContext[Job]?.children?.forEach { child ->
            if (child !== callerJob) {
                child.cancel()
            }
        }
        backgroundSyncJobs.toList().forEach { job ->
            if (job !== callerJob) {
                job.cancel()
            }
        }
        backgroundSyncJobs.clear()
        pendingMenuPushUpdatedAt.clear()
        inFlightMenuUploads.clear()
        inFlightBahanUploads.clear()

        val prevId = previousUserId.trim()
        if (prevId.isNotBlank()) {
            SyncDeleteTombstoneStore.clearAllForUser(prevId)
            PendingSyncStore.clearAllForUser(prevId)
        }
        val cachedId = cachedCloudUserId.trim()
        if (cachedId.isNotBlank() && cachedId != prevId) {
            SyncDeleteTombstoneStore.clearAllForUser(cachedId)
            PendingSyncStore.clearAllForUser(cachedId)
        }
        updateCachedCloudUserId("")
        persistLastCloudUserId("")

        if (clearForAccountSwitchAction != null) {
            clearForAccountSwitchAction.invoke()
        } else {
            clearLocalBusinessDataDirectly()
        }
    }

    suspend fun logoutCloudAccount(): Result<Unit> {
        val current = getPengaturanOnce()
        if (isAutoSyncEligible(current) && SupabaseManager.isConfigured()) {
            runCatching {
                withTimeoutOrNull(4_000L) {
                    flushPendingTransactionsIfEligible()
                }
            }
        }
        val previousUserId = current.userId
        val signOutResult = SupabaseManager.logout()
        clearLocalDataForAccountSwitch(previousUserId)
        return signOutResult
    }

    // Karyawan & Mode Akses
    val allKaryawan: Flow<List<Karyawan>> = karyawanDao.getAllKaryawan()
    val activeKaryawan: Flow<List<Karyawan>> = karyawanDao.getActiveKaryawan()

    suspend fun insertKaryawan(karyawan: Karyawan): Long {
        val now = System.currentTimeMillis()
        val id = karyawanDao.insertKaryawan(karyawan.copy(updatedAt = now))
        val saved = karyawan.copy(id = id, updatedAt = now)
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            SyncDeleteTombstoneStore.clearMatchingForRecreatedEntity(
                userId = pengaturan.userId,
                table = "karyawan",
                localId = saved.id,
                nameKey = saved.nama
            )
            PendingSyncStore.markPending(
                userId = pengaturan.userId,
                table = PendingSyncStore.TABLE_KARYAWAN,
                localId = saved.id,
                updatedAt = saved.updatedAt,
                unconfirmedOnServer = true
            )
        }
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.pushKaryawan(pengaturan.userId, saved)
            }
        }
        return id
    }

    suspend fun updateKaryawan(karyawan: Karyawan) {
        val updated = karyawan.copy(updatedAt = System.currentTimeMillis())
        karyawanDao.updateKaryawan(updated)
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            PendingSyncStore.markPending(
                userId = pengaturan.userId,
                table = PendingSyncStore.TABLE_KARYAWAN,
                localId = updated.id,
                updatedAt = updated.updatedAt
            )
        }
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.pushKaryawan(pengaturan.userId, updated)
            }
        }
    }

    suspend fun deleteKaryawan(karyawan: Karyawan) {
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            PendingSyncStore.removeEntry(pengaturan.userId, PendingSyncStore.TABLE_KARYAWAN, karyawan.id)
            SyncDeleteTombstoneStore.addTombstone(
                userId = pengaturan.userId,
                tombstone = SyncDeleteTombstone(
                    table = "karyawan",
                    localId = karyawan.id,
                    nameKey = karyawan.nama.trim()
                )
            )
        }
        karyawanDao.deleteKaryawan(karyawan)
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.deleteRemoteKaryawan(pengaturan.userId, karyawan.id, karyawan.nama)
            }
        }
    }

    suspend fun getKaryawanByNama(nama: String): Karyawan? =
        karyawanDao.getKaryawanByNama(nama)

    suspend fun switchToKaryawan(nama: String): Boolean {
        val current = getPengaturanOnce()
        if (!current.hasOwnerPin()) return false
        val cleanName = nama.trim().ifBlank { "Karyawan" }
        savePengaturan(
            current.copy(
                activeRole = "KARYAWAN",
                activeKaryawanNama = cleanName
            )
        )
        return true
    }

    suspend fun verifyAndSwitchToKaryawan(karyawanId: Long, inputPin: String): Boolean {
        val current = getPengaturanOnce()
        if (!current.hasOwnerPin()) return false
        val karyawan = karyawanDao.getKaryawanById(karyawanId) ?: return false
        if (!karyawan.isActive || karyawan.pin != inputPin) return false
        savePengaturan(
            current.copy(
                activeRole = "KARYAWAN",
                activeKaryawanNama = karyawan.nama.trim().ifBlank { "Karyawan" }
            )
        )
        return true
    }

    suspend fun switchToOwner(inputPin: String): Boolean {
        val current = getPengaturanOnce()
        if (!current.hasOwnerPin() || current.ownerPin != inputPin) return false
        savePengaturan(
            current.copy(
                activeRole = "OWNER",
                activeKaryawanNama = current.resolvedNamaPemilik()
            )
        )
        return true
    }

    suspend fun switchToOwnerWithBiometric(): Boolean {
        val current = getPengaturanOnce()
        if (!current.hasOwnerPin()) return false
        savePengaturan(
            current.copy(
                activeRole = "OWNER",
                activeKaryawanNama = current.resolvedNamaPemilik()
            )
        )
        return true
    }

    suspend fun skipLoginWithDefaultAccounts() {
        val current = getPengaturanOnce()
        val resolvedUserId = current.userId.ifBlank { "local-skip-admin" }
        val resolvedEmail = current.userEmail.ifBlank { "admin@qilo.local" }
        savePengaturan(
            current.copy(
                userId = resolvedUserId,
                userEmail = resolvedEmail,
                username = current.username.ifBlank { "admin" },
                namaPemilik = "admin",
                ownerPin = "000000",
                activeRole = "OWNER",
                activeKaryawanNama = "admin"
            )
        )
        val existingTestKasir = karyawanDao.getKaryawanByNama("Test")
        if (existingTestKasir == null) {
            karyawanDao.insertKaryawan(
                Karyawan(
                    nama = "Test",
                    pin = "000000",
                    isActive = true
                )
            )
        } else if (!existingTestKasir.isActive || existingTestKasir.pin != "000000") {
            karyawanDao.updateKaryawan(
                existingTestKasir.copy(
                    pin = "000000",
                    isActive = true
                )
            )
        }
    }

    suspend fun createOwnerPin(
        newPin: String,
        namaToko: String = "",
        securityQuestion: String = "",
        securityAnswer: String = ""
    ): Boolean {
        val current = getPengaturanOnce()
        if (current.hasOwnerPin()) return false
        if (newPin.length != 6 || !newPin.all { it.isDigit() }) return false
        val cleanNamaToko = namaToko.trim()
        val cleanQuestion = securityQuestion.trim()
        val cleanAnswer = securityAnswer.trim()
        saveUserPengaturan(
            current.copy(
                namaToko = if (cleanNamaToko.isNotBlank()) cleanNamaToko else current.namaToko,
                ownerPin = newPin,
                securityQuestion = cleanQuestion,
                securityAnswer = cleanAnswer,
                activeRole = "OWNER",
                activeKaryawanNama = current.resolvedNamaPemilik()
            )
        )
        return true
    }

    suspend fun verifyOwnerSecurityAnswer(answer: String): Boolean {
        val current = getPengaturanOnce()
        if (!current.hasOwnerPin()) return false
        if (current.securityQuestion.isBlank() || current.securityAnswer.isBlank()) return false
        return current.securityAnswer.trim().equals(answer.trim(), ignoreCase = true)
    }

    suspend fun resetOwnerPinWithSecurityAnswer(answer: String, newPin: String): Boolean {
        val current = getPengaturanOnce()
        if (!current.hasOwnerPin()) return false
        if (current.securityQuestion.isBlank() || current.securityAnswer.isBlank()) return false
        if (!current.securityAnswer.trim().equals(answer.trim(), ignoreCase = true)) return false
        if (newPin.length != 6 || !newPin.all { it.isDigit() }) return false
        saveUserPengaturan(
            current.copy(
                ownerPin = newPin,
                activeRole = "OWNER",
                activeKaryawanNama = current.resolvedNamaPemilik()
            )
        )
        return true
    }

    suspend fun updateOwnerSecurityQuestion(
        currentPin: String,
        securityQuestion: String,
        securityAnswer: String
    ): Boolean {
        val current = getPengaturanOnce()
        if (!current.hasOwnerPin() || current.ownerPin != currentPin) return false
        val cleanQuestion = securityQuestion.trim()
        val cleanAnswer = securityAnswer.trim()
        if (cleanQuestion.isBlank() || cleanAnswer.isBlank()) return false
        saveUserPengaturan(
            current.copy(
                securityQuestion = cleanQuestion,
                securityAnswer = cleanAnswer
            )
        )
        return true
    }

    suspend fun updateOwnerPin(oldPin: String, newPin: String): Boolean {
        val current = getPengaturanOnce()
        if (!current.hasOwnerPin() || current.ownerPin != oldPin) return false
        if (newPin.length != 6 || !newPin.all { it.isDigit() }) return false
        saveUserPengaturan(current.copy(ownerPin = newPin))
        return true
    }

    suspend fun updateNamaPemilik(namaBaru: String): Boolean {
        val cleanName = namaBaru.trim()
        if (cleanName.isBlank()) return false
        val current = getPengaturanOnce()
        if (!current.activeRole.equals("OWNER", ignoreCase = true)) return false
        saveUserPengaturan(
            current.copy(
                namaPemilik = cleanName,
                activeKaryawanNama = cleanName
            )
        )
        return true
    }

    // Menu & AddOn
    val allMenuWithResep: Flow<List<MenuWithResep>> = menuDao.getAllMenuWithResep()
    val allAddOnWithResep: Flow<List<AddOnWithResep>> = menuDao.getAllAddOnWithResep()

    suspend fun saveMenuWithResep(
        menuId: Long?,
        nama: String,
        kategori: String,
        hargaJual: Long,
        komposisi: List<Pair<Long, Double>>,
        hasAddOn: Boolean = false,
        allowedAddOnIds: List<Long> = emptyList(),
        isProdukJadi: Boolean = false,
        stokLangsung: Double = 0.0,
        stokMinimumLangsung: Double = 5.0,
        hppLangsung: Long = 0L
    ): Long {
        val previousMenu = menuId?.takeIf { it > 0L }?.let { menuDao.getMenuById(it) }
        val savedMenuId = menuDao.saveMenuWithResep(
            menuId = menuId,
            nama = nama,
            kategori = kategori,
            hargaJual = hargaJual,
            komposisi = komposisi,
            hasAddOn = hasAddOn,
            allowedAddOnIds = allowedAddOnIds,
            isProdukJadi = isProdukJadi,
            stokLangsung = stokLangsung,
            stokMinimumLangsung = stokMinimumLangsung,
            hppLangsung = hppLangsung
        )
        val savedMenu = menuDao.getMenuById(savedMenuId)
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            SyncDeleteTombstoneStore.clearMatchingForRecreatedEntity(
                userId = pengaturan.userId,
                table = "menus",
                localId = savedMenuId,
                cloudId = savedMenu?.cloudId.orEmpty(),
                nameKey = nama.trim()
            )
            markMenuPendingPush(
                menuId = savedMenuId,
                updatedAt = savedMenu?.updatedAt ?: System.currentTimeMillis(),
                unconfirmedOnServer = (menuId == null),
                userId = pengaturan.userId,
                cloudId = savedMenu?.cloudId.orEmpty()
            )
        }
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.pushMenuWithResep(
                    repository = this@PosRepository,
                    userId = pengaturan.userId,
                    menuId = savedMenuId,
                    previousNama = previousMenu?.nama.orEmpty(),
                    previousCloudId = previousMenu?.cloudId.orEmpty()
                )
            }
        }
        return savedMenuId
    }

    suspend fun toggleMenuAvailability(
        menuId: Long,
        isAvailable: Boolean
    ): Menu? {
        val existing = menuDao.getMenuById(menuId) ?: return null
        if (existing.isAvailable == isAvailable) return existing
        val now = System.currentTimeMillis()
        menuDao.updateMenuAvailability(
            menuId = menuId,
            isAvailable = isAvailable,
            updatedAt = now
        )
        val updatedMenu = menuDao.getMenuById(menuId) ?: existing.copy(
            isAvailable = isAvailable,
            updatedAt = now
        )
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            markMenuPendingPush(
                menuId = updatedMenu.id,
                updatedAt = updatedMenu.updatedAt,
                unconfirmedOnServer = false,
                userId = pengaturan.userId,
                cloudId = updatedMenu.cloudId,
                needsFullRowUpsert = true
            )
        }
        val shouldPushImmediately = isCloudLinkedUserId(pengaturan.userId) &&
            isDeviceOnline() &&
            (menuAvailabilityPushOverrideForTest != null || SupabaseManager.isConfigured())
        if (shouldPushImmediately) {
            val job = syncScope.launch {
                val overridePush = menuAvailabilityPushOverrideForTest
                if (overridePush != null) {
                    val pushed = runCatching { overridePush(pengaturan.userId, updatedMenu) }.getOrDefault(false)
                    if (pushed) {
                        clearMenuPendingPush(updatedMenu.id, updatedMenu.updatedAt, pengaturan.userId)
                    }
                } else {
                    SupabaseManager.pushMenuAvailability(
                        userId = pengaturan.userId,
                        menu = updatedMenu,
                        repository = this@PosRepository
                    )
                }
            }
            backgroundSyncJobs.add(job)
            lastBackgroundSyncJobForTest = job
            job.invokeOnCompletion { backgroundSyncJobs.remove(job) }
        }
        return updatedMenu
    }

    suspend fun restockProdukJadi(
        menuId: Long,
        jumlahTambah: Double,
        hargaBeliPerPcs: Long,
        stokMinimumBaru: Double? = null
    ): Menu {
        val updatedMenu = menuDao.restockProdukJadi(
            menuId = menuId,
            jumlahTambah = jumlahTambah,
            hargaBeliPerPcs = hargaBeliPerPcs,
            stokMinimumBaru = stokMinimumBaru
        )
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            markMenuPendingPush(
                menuId = updatedMenu.id,
                updatedAt = updatedMenu.updatedAt,
                unconfirmedOnServer = false,
                userId = pengaturan.userId,
                cloudId = updatedMenu.cloudId
            )
        }
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.pushMenuStock(
                    userId = pengaturan.userId,
                    menuList = listOf(updatedMenu),
                    repository = this@PosRepository
                )
                val newLogs = bahanBakuDao.getLogStokSinceOnce(updatedMenu.updatedAt)
                    .filter { it.itemId == updatedMenu.id && it.kategoriItem.contains("Produk", ignoreCase = true) }
                if (newLogs.isNotEmpty()) {
                    SupabaseManager.pushLogStok(pengaturan.userId, newLogs)
                }
            }
        }
        return updatedMenu
    }

    suspend fun updateProdukJadiStok(
        menuId: Long,
        nama: String,
        stokBaru: Double,
        hppBaru: Long,
        stokMinimumBaru: Double
    ): Menu {
        val previousMenu = menuDao.getMenuById(menuId)
        val updatedMenu = menuDao.updateProdukJadiStok(
            menuId = menuId,
            nama = nama,
            stokBaru = stokBaru,
            hppBaru = hppBaru,
            stokMinimumBaru = stokMinimumBaru
        )
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            markMenuPendingPush(
                menuId = updatedMenu.id,
                updatedAt = updatedMenu.updatedAt,
                unconfirmedOnServer = false,
                userId = pengaturan.userId,
                cloudId = updatedMenu.cloudId,
                needsFullRowUpsert = true
            )
        }
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.pushMenuStock(
                    userId = pengaturan.userId,
                    menuList = listOf(updatedMenu),
                    repository = this@PosRepository,
                    previousNamesByMenuId = previousMenu?.let { mapOf(it.id to it.nama) }.orEmpty()
                )
            }
        }
        return updatedMenu
    }

    suspend fun catatWasteProdukJadi(
        menuId: Long,
        jumlahRusak: Double,
        alasan: String
    ): LogWaste {
        val log = menuDao.catatWasteProdukJadi(
            menuId = menuId,
            jumlahRusak = jumlahRusak,
            alasan = alasan
        )
        val updatedMenu = menuDao.getMenuById(menuId)
        val pengaturan = getPengaturanOnce()
        if (updatedMenu != null && isCloudLinkedUserId(pengaturan.userId)) {
            markMenuPendingPush(
                menuId = updatedMenu.id,
                updatedAt = updatedMenu.updatedAt,
                unconfirmedOnServer = false,
                userId = pengaturan.userId,
                cloudId = updatedMenu.cloudId,
                needsFullRowUpsert = true
            )
        }
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                updatedMenu?.let {
                    SupabaseManager.pushMenuStock(
                        userId = pengaturan.userId,
                        menuList = listOf(it),
                        repository = this@PosRepository
                    )
                }
                SupabaseManager.pushWasteLog(
                    userId = pengaturan.userId,
                    logWaste = log,
                    tipeItem = "Produk Jadi",
                    namaKasir = activeCashierName(pengaturan)
                )
            }
        }
        return log
    }

    suspend fun deleteMenu(menu: Menu) {
        pendingMenuPushUpdatedAt.remove(menu.id)
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            PendingSyncStore.removeEntry(pengaturan.userId, PendingSyncStore.TABLE_MENUS, menu.id, menu.cloudId)
            SyncDeleteTombstoneStore.addTombstone(
                userId = pengaturan.userId,
                tombstone = SyncDeleteTombstone(
                    table = "menus",
                    cloudId = menu.cloudId.trim(),
                    localId = menu.id,
                    nameKey = menu.nama.trim()
                )
            )
        }
        menuDao.deleteResepMenuByMenuId(menu.id)
        menuDao.deleteMenuAddOnRefsByMenuId(menu.id)
        menuDao.deleteMenu(menu)
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.deleteRemoteMenu(
                    userId = pengaturan.userId,
                    localMenuId = menu.id,
                    nama = menu.nama,
                    cloudId = menu.cloudId
                )
            }
        }
    }

    suspend fun saveAddOnWithResep(
        addOnId: Long?,
        nama: String,
        hargaTambahan: Long,
        komposisi: List<Pair<Long, Double>>
    ): Long {
        val targetId = menuDao.saveAddOnWithResep(addOnId, nama, hargaTambahan, komposisi)
        val savedAddOn = menuDao.getAllAddOnsOnce().firstOrNull { it.id == targetId }
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            SyncDeleteTombstoneStore.clearMatchingForRecreatedEntity(
                userId = pengaturan.userId,
                table = "add_ons",
                localId = targetId,
                nameKey = nama.trim()
            )
            PendingSyncStore.markPending(
                userId = pengaturan.userId,
                table = PendingSyncStore.TABLE_ADD_ONS,
                localId = targetId,
                updatedAt = savedAddOn?.updatedAt ?: System.currentTimeMillis(),
                unconfirmedOnServer = (addOnId == null)
            )
        }
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.pushAddOnWithResep(this@PosRepository, pengaturan.userId, targetId)
            }
        }
        return targetId
    }

    suspend fun deleteAddOn(addOn: AddOn) {
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            PendingSyncStore.removeEntry(pengaturan.userId, PendingSyncStore.TABLE_ADD_ONS, addOn.id)
            SyncDeleteTombstoneStore.addTombstone(
                userId = pengaturan.userId,
                tombstone = SyncDeleteTombstone(
                    table = "add_ons",
                    localId = addOn.id,
                    nameKey = addOn.nama.trim()
                )
            )
        }
        menuDao.deleteResepAddOnByAddOnId(addOn.id)
        menuDao.deleteMenuAddOnRefsByAddOnId(addOn.id)
        menuDao.deleteAddOn(addOn)
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.deleteRemoteAddOn(pengaturan.userId, addOn.id, addOn.nama)
            }
        }
    }

    // Transaksi, HoldOrder & Kas Kecil
    val allTransaksi: Flow<List<TransaksiWithDetails>> = transaksiDao.getAllTransaksiWithDetails()
    val allHoldOrders: Flow<List<HoldOrder>> = transaksiDao.getAllHoldOrders()
    val allPengeluaranKas: Flow<List<PengeluaranKas>> = transaksiDao.getAllPengeluaranKas()

    fun getTransaksiByPeriod(startTime: Long, endTime: Long): Flow<List<TransaksiWithDetails>> =
        transaksiDao.getTransaksiByPeriod(startTime, endTime)

    fun getPengeluaranKasByPeriod(startTime: Long, endTime: Long): Flow<List<PengeluaranKas>> =
        transaksiDao.getPengeluaranKasByPeriod(startTime, endTime)

    suspend fun prosesCheckout(
        items: List<CheckoutLineRequest>,
        tipeDiskon: String,
        nilaiDiskon: Long,
        metodePembayaran: String,
        uangDiterimaInput: Long,
        namaPelanggan: String,
        holdOrderId: Long?,
        namaKasir: String = "Pemilik",
        tipePesanan: String = "Dine-In",
        nomorMeja: String = "",
        pajakPersen: Double = 0.0,
        serviceChargePersen: Double = 0.0,
        nominalTunaiSplitInput: Long = 0L,
        nomorStrukOverride: String? = null,
        keteranganDiskon: String = "",
        cashRoundingStep: Int = 0,
        cashRoundingMode: String = "NEAREST",
        onCloudSyncWarning: ((String) -> Unit)? = null
    ): TransaksiWithDetails {
        val holdToDelete = holdOrderId?.let { transaksiDao.getHoldOrderById(it) }
        val pengaturanBefore = getPengaturanOnce()
        if (holdToDelete != null && pengaturanBefore.userId.isNotBlank() && !pengaturanBefore.userId.startsWith("local-skip")) {
            SyncDeleteTombstoneStore.addTombstone(
                userId = pengaturanBefore.userId,
                tombstone = SyncDeleteTombstone(
                    table = "hold_orders",
                    cloudId = holdToDelete.cloudId,
                    localId = holdToDelete.id,
                    nameKey = holdToDelete.namaPelangganAtauMeja.trim(),
                    timestampKey = holdToDelete.waktuHold
                )
            )
        }
        val twd = transaksiDao.prosesCheckout(
            items = items,
            tipeDiskon = tipeDiskon,
            nilaiDiskon = nilaiDiskon,
            metodePembayaran = metodePembayaran,
            uangDiterimaInput = uangDiterimaInput,
            namaPelanggan = namaPelanggan,
            holdOrderId = holdOrderId,
            namaKasir = namaKasir,
            tipePesanan = tipePesanan,
            nomorMeja = nomorMeja,
            pajakPersen = pajakPersen,
            serviceChargePersen = serviceChargePersen,
            nominalTunaiSplitInput = nominalTunaiSplitInput,
            activeShiftDeviceId = deviceId,
            nomorStrukOverride = nomorStrukOverride,
            keteranganDiskon = keteranganDiskon,
            cashRoundingStep = cashRoundingStep,
            cashRoundingMode = cashRoundingMode
        )
        return pushAffectedStocksAndTransaksi(
            twd = twd,
            includeStocks = true,
            isVoidReturn = false,
            deletedHoldOrder = holdToDelete,
            onCloudSyncWarning = onCloudSyncWarning,
            awaitCloudSync = false
        )
    }

    suspend fun voidTransaksi(
        transaksiId: Long,
        alasan: String,
        voidOleh: String,
        kembalikanStok: Boolean,
        onCloudSyncWarning: ((String) -> Unit)? = null
    ): TransaksiWithDetails {
        val twd = transaksiDao.voidTransaksi(
            transaksiId = transaksiId,
            alasan = alasan,
            voidOleh = voidOleh,
            kembalikanStok = kembalikanStok,
            activeShiftDeviceId = deviceId
        )
        return pushAffectedStocksAndTransaksi(
            twd = twd,
            includeStocks = kembalikanStok,
            isVoidReturn = true,
            onCloudSyncWarning = onCloudSyncWarning,
            awaitCloudSync = true
        )
    }

    private suspend fun pushAffectedStocksAndTransaksi(
        twd: TransaksiWithDetails,
        includeStocks: Boolean,
        isVoidReturn: Boolean = false,
        deletedHoldOrder: HoldOrder? = null,
        onCloudSyncWarning: ((String) -> Unit)? = null,
        awaitCloudSync: Boolean = false
    ): TransaksiWithDetails {
        val pengaturan = getPengaturanOnce()
        val bahanDeltas = linkedMapOf<Long, Double>()
        val menuDeltas = linkedMapOf<Long, Double>()
        val sign = if (isVoidReturn) 1.0 else -1.0
        if (includeStocks) {
            twd.details.forEach { detail ->
                PotonganBahanItem.fromJson(detail.rincianPotongBahan).forEach { pot ->
                    if (pot.jumlahTerpotong <= 0.0) return@forEach
                    val delta = sign * pot.jumlahTerpotong
                    if (pot.bahanId > 0L) {
                        bahanDeltas[pot.bahanId] = (bahanDeltas[pot.bahanId] ?: 0.0) + delta
                    } else if (pot.bahanId < 0L) {
                        val menuId = -pot.bahanId
                        menuDeltas[menuId] = (menuDeltas[menuId] ?: 0.0) + delta
                    }
                }
            }
        }
        val updatedBahan = bahanDeltas.keys.mapNotNull { bahanBakuDao.getBahanById(it) }
        val updatedMenus = menuDeltas.keys.mapNotNull { menuDao.getMenuById(it) }

        val updatedShift = shiftDao.getActiveShiftOnce(deviceId)
        val canPushViaTestOverride = checkoutPushOverrideForTest != null &&
            pengaturan.userId.isNotBlank() &&
            !pengaturan.userId.startsWith("local-skip") &&
            pengaturan.autoSyncEnabled
        val willSyncImmediatelyOnline = canPushViaTestOverride || isAutoSyncEligible(pengaturan)

        if (isCloudLinkedUserId(pengaturan.userId)) {
            val fullUpsertForVoidOffline = isVoidReturn && !willSyncImmediatelyOnline
            updatedBahan.forEach { bahan ->
                markBahanPendingPush(
                    bahanId = bahan.id,
                    updatedAt = bahan.updatedAt,
                    unconfirmedOnServer = false,
                    userId = pengaturan.userId,
                    needsFullRowUpsert = fullUpsertForVoidOffline
                )
            }
            updatedMenus.forEach { menu ->
                markMenuPendingPush(
                    menuId = menu.id,
                    updatedAt = menu.updatedAt,
                    unconfirmedOnServer = false,
                    userId = pengaturan.userId,
                    cloudId = menu.cloudId,
                    needsFullRowUpsert = fullUpsertForVoidOffline
                )
            }
            if (updatedShift != null) {
                PendingSyncStore.markPending(
                    userId = pengaturan.userId,
                    table = PendingSyncStore.TABLE_SHIFT,
                    localId = updatedShift.id,
                    cloudId = updatedShift.cloudId,
                    updatedAt = updatedShift.updatedAt.coerceAtLeast(System.currentTimeMillis())
                )
            }
        }

        if (!willSyncImmediatelyOnline) {
            // Offline-first: return immediately after saving local Room + pending_sync flags
            return twd
        }

        lastBackgroundCheckoutWarningForTest = null
        val backgroundJob = syncScope.launch(Dispatchers.IO) {
            withSyncTracking {
                checkoutSyncMutex.withLock {
                    val overridePush = checkoutPushOverrideForTest
                    val primaryTimeoutMs = when {
                        overridePush != null -> 7_000L
                        awaitCloudSync -> 15_000L
                        else -> 25_000L
                    }
                    var pushTrxSucceeded = true
                    var fullUpsertedBahanIds = emptySet<Long>()
                    var fullUpsertedMenuIds = emptySet<Long>()

                    val completedOutcome = withTimeoutOrNull(primaryTimeoutMs) {
                        var warning: String? = null
                        if (overridePush != null) {
                            val freshBahan = bahanDeltas.keys.mapNotNull { bahanBakuDao.getBahanById(it) }
                            val freshMenus = menuDeltas.keys.mapNotNull { menuDao.getMenuById(it) }
                            val pushRes = overridePush.invoke(
                                pengaturan.userId,
                                twd,
                                freshBahan,
                                freshMenus,
                                bahanDeltas,
                                menuDeltas
                            )
                            pushTrxSucceeded = pushRes.isSuccess
                            warning = pushRes.exceptionOrNull()?.let { err ->
                                StartupCrashLogger.logException(null, "PushCheckoutOrVoid", err)
                                err.message ?: SupabaseManager.conciseSyncError(err)
                            }
                        } else {
                            val currentLocal = transaksiDao.getTransaksiWithDetailsById(twd.transaksi.id)
                            if (currentLocal != null && (!currentLocal.transaksi.isSynced || isVoidReturn)) {
                                val freshBahan = bahanDeltas.keys.mapNotNull { bahanBakuDao.getBahanById(it) }
                                val freshMenus = menuDeltas.keys.mapNotNull { menuDao.getMenuById(it) }
                                val pushRes = SupabaseManager.pushCheckoutOrVoidWithReport(
                                    repository = this@PosRepository,
                                    userId = pengaturan.userId,
                                    transaksiWithDetails = currentLocal,
                                    updatedBahan = freshBahan,
                                    updatedProdukJadiMenus = freshMenus,
                                    bahanDeltas = bahanDeltas,
                                    menuDeltas = menuDeltas
                                )
                                pushTrxSucceeded = pushRes.isSuccess
                                pushRes.getOrNull()?.let { report ->
                                    fullUpsertedBahanIds = report.fullUpsertedBahanIds
                                    fullUpsertedMenuIds = report.fullUpsertedMenuIds
                                }
                                warning = pushRes.exceptionOrNull()?.let { err ->
                                    StartupCrashLogger.logException(null, "PushCheckoutOrVoid", err)
                                    err.message ?: SupabaseManager.conciseSyncError(err)
                                }
                            }
                        }
                        warning to true
                    }

                    val timedOut = completedOutcome == null
                    val trxSyncWarning = completedOutcome?.first
                    if (!trxSyncWarning.isNullOrBlank()) {
                        lastBackgroundCheckoutWarningForTest = trxSyncWarning
                        onCloudSyncWarning?.invoke(trxSyncWarning)
                    } else if (timedOut) {
                        val timeoutMsg = "Koneksi internet lambat, transaksi disimpan lokal & disinkronkan di latar belakang."
                        lastBackgroundCheckoutWarningForTest = timeoutMsg
                        onCloudSyncWarning?.invoke(timeoutMsg)
                    }

                    if (!timedOut) {
                        val secondaryTimeoutMs = if (overridePush != null) 7_000L else 20_000L
                        withTimeoutOrNull(secondaryTimeoutMs) {
                            if (deletedHoldOrder != null) {
                                val holdRes = holdDeleteOverrideForTest?.invoke(pengaturan.userId, deletedHoldOrder)
                                    ?: SupabaseManager.deleteRemoteHoldOrder(pengaturan.userId, deletedHoldOrder)
                                holdRes.onFailure { err ->
                                    StartupCrashLogger.logException(null, "DeleteRemoteHoldOrderCheckout", err)
                                }
                            }
                            if (updatedShift != null) {
                                val latestShift = shiftDao.getActiveShiftOnce(deviceId) ?: updatedShift
                                val shiftRes = shiftPushOverrideForTest?.invoke(pengaturan.userId, latestShift)
                                    ?: SupabaseManager.pushShiftKasir(pengaturan.userId, latestShift)
                                shiftRes.onFailure { err ->
                                    StartupCrashLogger.logException(null, "PushShiftCheckout", err)
                                }
                            }

                            val remainingUnsynced = transaksiDao.getUnsyncedTransaksiOnce()
                                .filter { it.id != twd.transaksi.id }
                            if (remainingUnsynced.isNotEmpty() && pushTrxSucceeded) {
                                val flushRes = pendingFlushOverrideForTest?.invoke(pengaturan.userId)
                                    ?: SupabaseManager.pushPendingUnsyncedTransaksi(
                                        repository = this@PosRepository,
                                        userId = pengaturan.userId,
                                        skipDeltaForBahanIds = fullUpsertedBahanIds,
                                        skipDeltaForMenuIds = fullUpsertedMenuIds
                                    )
                                flushRes.onFailure { err ->
                                    StartupCrashLogger.logException(null, "PushPendingOfflineOnCheckout", err)
                                }
                            }
                        }
                    }
                }
            }
        }
        backgroundSyncJobs.add(backgroundJob)
        lastBackgroundSyncJobForTest = backgroundJob
        backgroundJob.invokeOnCompletion { backgroundSyncJobs.remove(backgroundJob) }

        if (awaitCloudSync) {
            backgroundJob.join()
            return transaksiDao.getTransaksiWithDetailsById(twd.transaksi.id) ?: twd
        }
        return twd
    }

    suspend fun stockOpnameMassal(
        bahanEntries: List<OpnameBahanEntry>,
        produkEntries: List<OpnameProdukEntry>
    ): Int {
        val opnameBefore = System.currentTimeMillis()
        val beforeBahanMap = bahanEntries.mapNotNull { bahanBakuDao.getBahanById(it.bahanId) }
            .associateBy { it.id }
        val beforeMenuMap = produkEntries.mapNotNull { menuDao.getMenuById(it.menuId) }
            .associateBy { it.id }
        val countBahan = if (bahanEntries.isNotEmpty()) {
            bahanBakuDao.stockOpnameMassalBahan(bahanEntries)
        } else 0
        val countProduk = if (produkEntries.isNotEmpty()) {
            menuDao.stockOpnameMassalProdukJadi(produkEntries)
        } else 0
        val total = countBahan + countProduk
        if (total > 0) {
            val bahanDeltas = bahanEntries.mapNotNull { entry ->
                val before = beforeBahanMap[entry.bahanId] ?: return@mapNotNull null
                val delta = entry.stokFisik - before.stok
                if (abs(delta) > 1e-6) entry.bahanId to delta else null
            }.toMap()
            val menuDeltas = produkEntries.mapNotNull { entry ->
                val before = beforeMenuMap[entry.menuId] ?: return@mapNotNull null
                val delta = entry.stokFisik - before.stokLangsung
                if (abs(delta) > 1e-6) entry.menuId to delta else null
            }.toMap()

            val pengaturan = getPengaturanOnce()
            val updatedBahan = bahanDeltas.keys.mapNotNull { bahanBakuDao.getBahanById(it) }
            val updatedMenus = menuDeltas.keys.mapNotNull { menuDao.getMenuById(it) }
            if (isCloudLinkedUserId(pengaturan.userId)) {
                updatedBahan.forEach { bahan ->
                    markBahanPendingPush(
                        bahanId = bahan.id,
                        updatedAt = bahan.updatedAt,
                        unconfirmedOnServer = false,
                        userId = pengaturan.userId,
                        needsFullRowUpsert = true
                    )
                }
                updatedMenus.forEach { menu ->
                    markMenuPendingPush(
                        menuId = menu.id,
                        updatedAt = menu.updatedAt,
                        unconfirmedOnServer = false,
                        userId = pengaturan.userId,
                        cloudId = menu.cloudId,
                        needsFullRowUpsert = true
                    )
                }
            }

            if (isAutoSyncEligible(pengaturan)) {
                syncScope.launch {
                    if (updatedBahan.isNotEmpty()) {
                        SupabaseManager.pushBahanStock(
                            userId = pengaturan.userId,
                            bahanList = updatedBahan,
                            repository = this@PosRepository
                        )
                    }
                    if (updatedMenus.isNotEmpty()) {
                        SupabaseManager.pushMenuStock(
                            userId = pengaturan.userId,
                            menuList = updatedMenus,
                            repository = this@PosRepository
                        )
                    }
                    val opnameLogs = bahanBakuDao.getLogStokSinceOnce(opnameBefore)
                        .filter { it.tipeAksi == "OPNAME" }
                    if (opnameLogs.isNotEmpty()) {
                        SupabaseManager.pushLogStok(pengaturan.userId, opnameLogs)
                    }
                }
            }
        }
        return total
    }

    // Shift Kasir (diisolasi per perangkat melalui deviceId)
    val activeShift: Flow<ShiftKasir?> = shiftDao.observeActiveShift(deviceId)
    val allShifts: Flow<List<ShiftKasir>> = shiftDao.getAllShifts()
    val recentClosedShifts: Flow<List<ShiftKasir>> = shiftDao.getRecentClosedShifts(20)

    fun computeShiftLiveSummary(
        activeShift: ShiftKasir?,
        closedShifts: List<ShiftKasir>,
        allTransaksi: List<TransaksiWithDetails>,
        allPengeluaran: List<PengeluaranKas>
    ): ShiftLiveSummary {
        if (activeShift == null || activeShift.status != "BUKA") {
            return ShiftLiveSummary(
                activeShift = null,
                recentClosedShifts = closedShifts
            )
        }
        val shiftSales = allTransaksi.filter {
            !it.transaksi.isVoid && it.transaksi.waktuTransaksi >= activeShift.waktuBuka
        }
        val penjualanTunai = shiftSales.sumOf { it.transaksi.effectiveTunai() }
        val penjualanQris = shiftSales.sumOf { it.transaksi.effectiveQris() }
        val totalOmzet = shiftSales.sumOf { it.transaksi.totalBayar }
        val kasKecilCash = allPengeluaran
            .filter { it.waktu >= activeShift.waktuBuka && !it.metodePembayaran.equals("QRIS", ignoreCase = true) }
            .sumOf { it.nominal }
        val uangDiharapkan = activeShift.modalAwal + penjualanTunai - kasKecilCash
        return ShiftLiveSummary(
            activeShift = activeShift,
            recentClosedShifts = closedShifts,
            modalAwal = activeShift.modalAwal,
            penjualanTunai = penjualanTunai,
            penjualanQris = penjualanQris,
            totalOmzet = totalOmzet,
            kasKecilCash = kasKecilCash,
            uangDiharapkan = uangDiharapkan,
            jumlahTransaksi = shiftSales.size
        )
    }

    private suspend fun refreshActiveShiftLiveTotals(): ShiftKasir? {
        val active = shiftDao.getActiveShiftOnce(deviceId) ?: return null
        if (active.status != "BUKA") return null
        val sales = transaksiDao.getTransaksiSinceOnce(active.waktuBuka)
            .filter { !it.transaksi.isVoid }
        val pengeluaran = transaksiDao.getPengeluaranSinceOnce(active.waktuBuka)
        val penjualanTunai = sales.sumOf { it.transaksi.effectiveTunai() }
        val penjualanQris = sales.sumOf { it.transaksi.effectiveQris() }
        val kasKecilCash = pengeluaran
            .filter { !it.metodePembayaran.equals("QRIS", ignoreCase = true) }
            .sumOf { it.nominal }
        val uangDiharapkan = active.modalAwal + penjualanTunai - kasKecilCash
        val now = System.currentTimeMillis()
        val resolvedDeviceId = active.deviceId.ifBlank { deviceId }
        val updated = active.copy(
            totalPenjualanTunai = penjualanTunai,
            totalPenjualanQris = penjualanQris,
            totalKasKecilCash = kasKecilCash,
            uangDiharapkan = uangDiharapkan,
            jumlahTransaksi = sales.size,
            deviceId = resolvedDeviceId,
            updatedAt = now
        )
        if (updated.totalPenjualanTunai != active.totalPenjualanTunai ||
            updated.totalPenjualanQris != active.totalPenjualanQris ||
            updated.totalKasKecilCash != active.totalKasKecilCash ||
            updated.uangDiharapkan != active.uangDiharapkan ||
            updated.jumlahTransaksi != active.jumlahTransaksi ||
            updated.deviceId != active.deviceId
        ) {
            shiftDao.updateShift(updated)
            return updated
        }
        return null
    }

    suspend fun bukaShift(
        modalAwal: Long,
        catatanBuka: String = ""
    ): ShiftKasir {
        require(modalAwal >= 0L) { "Modal awal tidak boleh negatif" }
        val existingOpen = shiftDao.getActiveShiftOnce(deviceId)
        if (existingOpen != null) {
            throw IllegalStateException("Masih ada shift aktif atas nama ${existingOpen.namaKasir}. Tutup shift terlebih dahulu.")
        }
        val pengaturan = getPengaturanOnce()
        val effectiveModal = if (pengaturan.shiftUseModalAwal) modalAwal else 0L
        val namaKasir = if (pengaturan.activeRole == "KARYAWAN" && pengaturan.hasOwnerPin()) {
            pengaturan.activeKaryawanNama.trim().ifBlank { "Karyawan" }
        } else {
            pengaturan.resolvedNamaPemilik()
        }
        val now = System.currentTimeMillis()
        val shift = ShiftKasir(
            namaKasir = namaKasir,
            waktuBuka = now,
            waktuTutup = 0L,
            modalAwal = effectiveModal,
            uangDiharapkan = effectiveModal,
            status = "BUKA",
            catatanBuka = catatanBuka.trim(),
            cloudId = UUID.randomUUID().toString(),
            deviceId = deviceId,
            updatedAt = now
        )
        val id = shiftDao.insertShift(shift)
        val saved = shift.copy(id = id)
        if (isCloudLinkedUserId(pengaturan.userId)) {
            PendingSyncStore.markPending(
                userId = pengaturan.userId,
                table = PendingSyncStore.TABLE_SHIFT,
                localId = saved.id,
                cloudId = saved.cloudId,
                updatedAt = saved.updatedAt,
                unconfirmedOnServer = true
            )
        }
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.pushShiftKasir(pengaturan.userId, saved)
            }
        }
        return saved
    }

    suspend fun updateShift(shift: ShiftKasir) {
        val updated = shift.copy(
            deviceId = shift.deviceId.ifBlank { deviceId },
            updatedAt = System.currentTimeMillis()
        )
        shiftDao.updateShift(updated)
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            PendingSyncStore.markPending(
                userId = pengaturan.userId,
                table = PendingSyncStore.TABLE_SHIFT,
                localId = updated.id,
                cloudId = updated.cloudId,
                updatedAt = updated.updatedAt
            )
        }
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.pushShiftKasir(pengaturan.userId, updated)
            }
        }
    }

    suspend fun tutupShift(
        uangFisikAkhir: Long,
        catatanTutup: String = ""
    ): ShiftKasir {
        require(uangFisikAkhir >= 0L) { "Uang fisik akhir tidak boleh negatif" }
        val activeShift = shiftDao.getActiveShiftOnce(deviceId)
            ?: throw IllegalStateException("Tidak ada shift kasir yang sedang dibuka")

        val sales = transaksiDao.getTransaksiSinceOnce(activeShift.waktuBuka)
            .filter { !it.transaksi.isVoid }
        val pengeluaran = transaksiDao.getPengeluaranSinceOnce(activeShift.waktuBuka)
        val penjualanTunai = sales.sumOf { it.transaksi.effectiveTunai() }
        val penjualanQris = sales.sumOf { it.transaksi.effectiveQris() }
        val kasKecilCash = pengeluaran
            .filter { !it.metodePembayaran.equals("QRIS", ignoreCase = true) }
            .sumOf { it.nominal }
        val uangDiharapkan = activeShift.modalAwal + penjualanTunai - kasKecilCash
        val selisih = uangFisikAkhir - uangDiharapkan
        val now = System.currentTimeMillis()

        val closed = activeShift.copy(
            waktuTutup = now,
            totalPenjualanTunai = penjualanTunai,
            totalPenjualanQris = penjualanQris,
            totalKasKecilCash = kasKecilCash,
            uangDiharapkan = uangDiharapkan,
            uangFisikAkhir = uangFisikAkhir,
            selisih = selisih,
            jumlahTransaksi = sales.size,
            status = "TUTUP",
            catatanTutup = catatanTutup.trim(),
            deviceId = activeShift.deviceId.ifBlank { deviceId },
            updatedAt = now
        )
        shiftDao.updateShift(closed)
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            PendingSyncStore.markPending(
                userId = pengaturan.userId,
                table = PendingSyncStore.TABLE_SHIFT,
                localId = closed.id,
                cloudId = closed.cloudId,
                updatedAt = closed.updatedAt
            )
        }
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.pushShiftKasir(pengaturan.userId, closed)
            }
        }
        return closed
    }

    suspend fun insertHoldOrder(holdOrder: HoldOrder): Long {
        val id = transaksiDao.insertHoldOrder(holdOrder)
        val initialSaved = holdOrder.copy(id = id)
        val existingOrderCode = HoldOrderItemDraft.extractOrderCodeFromItemsJson(initialSaved.itemsJson)
        val saved = if (existingOrderCode.isBlank()) {
            val resolvedCode = HoldOrderItemDraft.resolveDisplayOrderNumber(initialSaved)
            val updatedItemsJson = HoldOrderItemDraft.attachOrderCodeToItemsJson(initialSaved.itemsJson, resolvedCode)
            if (updatedItemsJson != initialSaved.itemsJson) {
                initialSaved.copy(itemsJson = updatedItemsJson).also {
                    transaksiDao.updateHoldOrder(it)
                }
            } else {
                initialSaved
            }
        } else {
            initialSaved
        }
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            PendingSyncStore.markPending(
                userId = pengaturan.userId,
                table = PendingSyncStore.TABLE_HOLD_ORDERS,
                localId = saved.id,
                cloudId = saved.cloudId,
                updatedAt = saved.updatedAt.coerceAtLeast(System.currentTimeMillis()),
                unconfirmedOnServer = true
            )
        }
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.pushHoldOrder(pengaturan.userId, saved)
            }
        }
        return id
    }

    suspend fun getHoldOrderById(id: Long): HoldOrder? = transaksiDao.getHoldOrderById(id)

    suspend fun deleteHoldOrder(holdOrder: HoldOrder) {
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            PendingSyncStore.removeEntry(pengaturan.userId, PendingSyncStore.TABLE_HOLD_ORDERS, holdOrder.id, holdOrder.cloudId)
            SyncDeleteTombstoneStore.addTombstone(
                userId = pengaturan.userId,
                tombstone = SyncDeleteTombstone(
                    table = "hold_orders",
                    cloudId = holdOrder.cloudId,
                    localId = holdOrder.id,
                    nameKey = holdOrder.namaPelangganAtauMeja.trim(),
                    timestampKey = holdOrder.waktuHold
                )
            )
        }
        transaksiDao.deleteHoldOrder(holdOrder)
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.deleteRemoteHoldOrder(pengaturan.userId, holdOrder)
            }
        }
    }

    suspend fun insertPengeluaranKas(pengeluaran: PengeluaranKas): Long {
        val id = transaksiDao.insertPengeluaranKas(pengeluaran)
        val saved = pengeluaran.copy(id = id)
        val pengaturanBefore = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturanBefore.userId)) {
            PendingSyncStore.markPending(
                userId = pengaturanBefore.userId,
                table = PendingSyncStore.TABLE_PENGELUARAN,
                localId = saved.id,
                cloudId = saved.cloudId,
                updatedAt = saved.waktu.coerceAtLeast(System.currentTimeMillis()),
                unconfirmedOnServer = true
            )
        }
        syncScope.launch {
            runCatching {
                val pengaturan = getPengaturanOnce()
                val updatedShift = refreshActiveShiftLiveTotals()
                if (isAutoSyncEligible(pengaturan)) {
                    SupabaseManager.pushPengeluaranKas(pengaturan.userId, saved)
                    if (updatedShift != null) {
                        SupabaseManager.pushShiftKasir(pengaturan.userId, updatedShift)
                    }
                }
            }
        }
        return id
    }

    suspend fun deletePengeluaranKas(pengeluaran: PengeluaranKas) {
        val pengaturan = getPengaturanOnce()
        if (isCloudLinkedUserId(pengaturan.userId)) {
            PendingSyncStore.removeEntry(pengaturan.userId, PendingSyncStore.TABLE_PENGELUARAN, pengeluaran.id, pengeluaran.cloudId)
            SyncDeleteTombstoneStore.addTombstone(
                userId = pengaturan.userId,
                tombstone = SyncDeleteTombstone(
                    table = "pengeluaran_kas",
                    cloudId = pengeluaran.cloudId,
                    localId = pengeluaran.id,
                    nameKey = pengeluaran.keterangan.trim(),
                    secondaryId = pengeluaran.nominal.toString(),
                    timestampKey = pengeluaran.waktu
                )
            )
        }
        transaksiDao.deletePengeluaranKas(pengeluaran)
        syncScope.launch {
            runCatching {
                val updatedShift = refreshActiveShiftLiveTotals()
                if (isAutoSyncEligible(pengaturan)) {
                    SupabaseManager.deleteRemotePengeluaranKas(pengaturan.userId, pengeluaran)
                    if (updatedShift != null) {
                        SupabaseManager.pushShiftKasir(pengaturan.userId, updatedShift)
                    }
                }
            }
        }
    }

    // Cloud Sync Data Helpers
    suspend fun getAllKategoriOnce(): List<Kategori> = kategoriDao.getAllKategoriOnce()

    suspend fun getAllKaryawanOnce(): List<Karyawan> = karyawanDao.getAllKaryawanOnce()

    suspend fun getAllMenusOnce(): List<Menu> = menuDao.getAllMenusOnce()

    suspend fun getAllMenusWithResepOnce(): List<MenuWithResep> = menuDao.getAllMenusWithResepOnce()

    suspend fun getAllAddOnsWithResepOnce(): List<AddOnWithResep> = menuDao.getAllAddOnsWithResepOnce()

    suspend fun getAllBahanOnce(): List<BahanBaku> = bahanBakuDao.getAllBahanOnce()

    suspend fun getAllLogWasteOnce(): List<LogWaste> = bahanBakuDao.getAllLogWasteOnce()

    suspend fun getAllLogStokOnce(): List<LogStok> = bahanBakuDao.getAllLogStokOnce()

    suspend fun getAllShiftsOnce(): List<ShiftKasir> = shiftDao.getAllShiftsOnce()

    suspend fun getAllHoldOrdersOnce(): List<HoldOrder> = transaksiDao.getAllHoldOrdersOnce()

    suspend fun getAllPengeluaranKasOnce(): List<PengeluaranKas> = transaksiDao.getAllPengeluaranKasOnce()

    suspend fun getAllTransaksiWithDetailsOnce(): List<TransaksiWithDetails> =
        transaksiDao.getAllTransaksiWithDetailsOnce()

    suspend fun getUnsyncedTransaksiWithDetailsOnce(): List<TransaksiWithDetails> =
        transaksiDao.getUnsyncedTransaksiWithDetailsOnce()

    suspend fun markTransaksiSynced(ids: List<Long>) {
        if (ids.isNotEmpty()) {
            transaksiDao.markTransaksiSynced(ids)
        }
    }

    private suspend fun hasOtherUnsyncedDeltaForItem(
        targetPotonganId: Long,
        excludeTransaksiId: Long
    ): Boolean {
        val others = transaksiDao.getUnsyncedTransaksiWithDetailsOnce()
            .filter { it.transaksi.id != excludeTransaksiId }
        if (others.isEmpty()) return false
        return others.any { twd ->
            twd.details.any { detail ->
                PotonganBahanItem.fromJson(detail.rincianPotongBahan).any { pot ->
                    pot.bahanId == targetPotonganId && pot.jumlahTerpotong > 0.0
                }
            }
        }
    }

    suspend fun updateLocalBahanStokFromServer(
        bahanId: Long,
        newStock: Double,
        updatedAt: Long = System.currentTimeMillis(),
        expectedLocalUpdatedAt: Long = 0L,
        excludeTransaksiId: Long = 0L
    ) {
        if (bahanId <= 0L) return
        val current = bahanBakuDao.getBahanById(bahanId) ?: return
        if (expectedLocalUpdatedAt > 0L && current.updatedAt > expectedLocalUpdatedAt) return
        if (hasOtherUnsyncedDeltaForItem(targetPotonganId = bahanId, excludeTransaksiId = excludeTransaksiId)) return
        bahanBakuDao.updateStokAbsolute(
            bahanId = bahanId,
            stokBaru = newStock,
            updatedAt = updatedAt
        )
    }

    suspend fun updateLocalMenuStokFromServer(
        menuId: Long,
        newStock: Double,
        updatedAt: Long = System.currentTimeMillis(),
        expectedLocalUpdatedAt: Long = 0L,
        excludeTransaksiId: Long = 0L
    ) {
        if (menuId <= 0L) return
        val current = menuDao.getMenuById(menuId) ?: return
        if (expectedLocalUpdatedAt > 0L && current.updatedAt > expectedLocalUpdatedAt) return
        if (hasOtherUnsyncedDeltaForItem(targetPotonganId = -menuId, excludeTransaksiId = excludeTransaksiId)) return
        menuDao.updateStokLangsung(
            menuId = menuId,
            stokBaru = newStock,
            updatedAt = updatedAt
        )
    }

    private data class MergedMasterMaps(
        val remoteBahanIdToLocalId: Map<String, Long>,
        val remoteMenuIdToLocalId: Map<String, Long>,
        val updatedOrInsertedMenuIds: Set<Long>,
        val remoteAddOnIdToLocalId: Map<String, Long>,
        val updatedOrInsertedAddOnIds: Set<Long>
    )

    suspend fun mergePulledCloudUpdates(
        remoteProfile: ProfileReadDto?,
        remoteMenus: List<MenuSyncDto>,
        remoteBahan: List<BahanBakuSyncDto>,
        remoteKategori: List<KategoriSyncDto> = emptyList(),
        remoteResep: List<ResepMenuSyncDto> = emptyList(),
        remoteKaryawan: List<KaryawanSyncDto> = emptyList(),
        remoteWasteLogs: List<WasteLogSyncDto> = emptyList(),
        remotePengeluaranKas: List<PengeluaranKasSyncDto> = emptyList(),
        remoteAddOns: List<AddOnSyncDto> = emptyList(),
        remoteResepAddOn: List<ResepAddOnSyncDto> = emptyList(),
        remoteMenuAddOnRefs: List<MenuAddOnCrossRefSyncDto> = emptyList(),
        remoteShifts: List<ShiftKasirSyncDto> = emptyList(),
        remoteLogStok: List<LogStokSyncDto> = emptyList(),
        remoteHoldOrders: List<HoldOrderSyncDto> = emptyList(),
        remoteTransaksi: List<TransaksiSyncDto> = emptyList(),
        fetchStatus: CloudFetchStatus = CloudFetchStatus(),
        pendingTombstones: List<SyncDeleteTombstone> = emptyList(),
        pruneMissingSyncedHoldOrders: Boolean = false,
        forceMasterOverwrite: Boolean = false
    ) {
        mergePulledCloudUpdatesWithReport(
            remoteProfile = remoteProfile,
            remoteMenus = remoteMenus,
            remoteBahan = remoteBahan,
            remoteKategori = remoteKategori,
            remoteResep = remoteResep,
            remoteKaryawan = remoteKaryawan,
            remoteWasteLogs = remoteWasteLogs,
            remotePengeluaranKas = remotePengeluaranKas,
            remoteAddOns = remoteAddOns,
            remoteResepAddOn = remoteResepAddOn,
            remoteMenuAddOnRefs = remoteMenuAddOnRefs,
            remoteShifts = remoteShifts,
            remoteLogStok = remoteLogStok,
            remoteHoldOrders = remoteHoldOrders,
            remoteTransaksi = remoteTransaksi,
            fetchStatus = fetchStatus,
            pendingTombstones = pendingTombstones,
            pruneMissingSyncedHoldOrders = pruneMissingSyncedHoldOrders,
            forceMasterOverwrite = forceMasterOverwrite
        )
    }

    suspend fun mergePulledCloudUpdatesWithReport(
        remoteProfile: ProfileReadDto?,
        remoteMenus: List<MenuSyncDto>,
        remoteBahan: List<BahanBakuSyncDto>,
        remoteKategori: List<KategoriSyncDto> = emptyList(),
        remoteResep: List<ResepMenuSyncDto> = emptyList(),
        remoteKaryawan: List<KaryawanSyncDto> = emptyList(),
        remoteWasteLogs: List<WasteLogSyncDto> = emptyList(),
        remotePengeluaranKas: List<PengeluaranKasSyncDto> = emptyList(),
        remoteAddOns: List<AddOnSyncDto> = emptyList(),
        remoteResepAddOn: List<ResepAddOnSyncDto> = emptyList(),
        remoteMenuAddOnRefs: List<MenuAddOnCrossRefSyncDto> = emptyList(),
        remoteShifts: List<ShiftKasirSyncDto> = emptyList(),
        remoteLogStok: List<LogStokSyncDto> = emptyList(),
        remoteHoldOrders: List<HoldOrderSyncDto> = emptyList(),
        remoteTransaksi: List<TransaksiSyncDto> = emptyList(),
        fetchStatus: CloudFetchStatus = CloudFetchStatus(),
        pendingTombstones: List<SyncDeleteTombstone> = emptyList(),
        pruneMissingSyncedHoldOrders: Boolean = false,
        forceMasterOverwrite: Boolean = false
    ): List<String> {
        val initialPengaturan = getPengaturanOnce()
        val lastSyncTime = initialPengaturan.lastSyncTime
        val effectiveTombstones = if (pendingTombstones.isNotEmpty() || initialPengaturan.userId.isBlank()) {
            pendingTombstones
        } else {
            SyncDeleteTombstoneStore.getTombstones(initialPengaturan.userId)
        }
        val mergeErrors = mutableListOf<String>()

        suspend fun <T> runMergeStep(tableLabel: String, fallback: T, block: suspend () -> T): T {
            return try {
                block()
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                mergeErrors.add("$tableLabel: ${e.message ?: "gagal memproses data"}")
                fallback
            }
        }

        runMergeStep("profiles", Unit) {
            mergeRemoteProfile(initialPengaturan, remoteProfile, forceOwnerNameUpdate = false)
        }
        runMergeStep("karyawan", Unit) {
            mergeRemoteKaryawan(
                remoteKaryawan = remoteKaryawan,
                fetchSucceeded = fetchStatus.karyawanSucceeded,
                lastSyncTime = lastSyncTime,
                tombstones = effectiveTombstones
            )
        }

        // 1. Kategori & Bahan Baku terlebih dahulu agar foreign key Menu, AddOn, & Resep aman
        val existingCategories = runMergeStep(
            "kategori",
            kategoriDao.getAllKategoriOnce().map { it.nama.trim().lowercase() }.toMutableSet()
        ) {
            mergeRemoteKategori(
                remoteKategori = remoteKategori,
                forceMasterOverwrite = forceMasterOverwrite,
                fetchSucceeded = fetchStatus.kategoriSucceeded,
                lastSyncTime = lastSyncTime,
                tombstones = effectiveTombstones
            )
        }
        val remoteBahanIdToLocalId = runMergeStep("bahan_baku", emptyMap()) {
            mergeRemoteBahan(
                remoteBahan = remoteBahan,
                forceMasterOverwrite = forceMasterOverwrite,
                fetchSucceeded = fetchStatus.bahanSucceeded,
                lastSyncTime = lastSyncTime,
                tombstones = effectiveTombstones
            )
        }

        // 2. Menus & Add-Ons (setelah Kategori & BahanBaku tersedia)
        val (remoteMenuIdToLocalId, updatedOrInsertedMenuIds) = runMergeStep("menus", emptyMap<String, Long>() to emptySet()) {
            mergeRemoteMenus(
                remoteMenus = remoteMenus,
                remoteResep = remoteResep,
                existingCategories = existingCategories,
                forceMasterOverwrite = forceMasterOverwrite,
                fetchSucceeded = fetchStatus.menusSucceeded,
                lastSyncTime = lastSyncTime,
                tombstones = effectiveTombstones
            )
        }
        val (remoteAddOnIdToLocalId, updatedOrInsertedAddOnIds) = runMergeStep("add_ons", emptyMap<String, Long>() to emptySet()) {
            mergeRemoteAddOns(
                remoteAddOns = remoteAddOns,
                forceMasterOverwrite = forceMasterOverwrite,
                fetchSucceeded = fetchStatus.addOnsSucceeded,
                lastSyncTime = lastSyncTime,
                tombstones = effectiveTombstones
            )
        }

        // 3. Resep Menu, Resep Add-On, & Menu-AddOn CrossRef
        val masterMaps = MergedMasterMaps(
            remoteBahanIdToLocalId = remoteBahanIdToLocalId,
            remoteMenuIdToLocalId = remoteMenuIdToLocalId,
            updatedOrInsertedMenuIds = updatedOrInsertedMenuIds,
            remoteAddOnIdToLocalId = remoteAddOnIdToLocalId,
            updatedOrInsertedAddOnIds = updatedOrInsertedAddOnIds
        )
        runMergeStep("resep_relasi", Unit) {
            mergeRemoteRecipesAndCrossRefs(
                remoteResep = remoteResep,
                remoteResepAddOn = remoteResepAddOn,
                remoteMenuAddOnRefs = remoteMenuAddOnRefs,
                masterMaps = masterMaps,
                lastSyncTime = lastSyncTime,
                fetchStatus = fetchStatus
            )
        }

        // 4-9. Log Waste, Log Stok, Kas Kecil, Shift Kasir, Hold Order, & Transaksi
        runMergeStep("waste_log", Unit) {
            mergeRemoteWasteLogs(
                remoteWasteLogs = remoteWasteLogs,
                fetchSucceeded = fetchStatus.wasteLogsSucceeded,
                lastSyncTime = lastSyncTime
            )
        }
        runMergeStep("log_stok", Unit) {
            mergeRemoteLogStok(
                remoteLogStok = remoteLogStok,
                fetchSucceeded = fetchStatus.logStokSucceeded,
                lastSyncTime = lastSyncTime
            )
        }
        runMergeStep("pengeluaran_kas", Unit) {
            mergeRemotePengeluaranKas(
                remotePengeluaranKas = remotePengeluaranKas,
                fetchSucceeded = fetchStatus.pengeluaranKasSucceeded,
                lastSyncTime = lastSyncTime,
                tombstones = effectiveTombstones
            )
        }
        runMergeStep("shift_kasir", Unit) {
            mergeRemoteShifts(
                remoteShifts = remoteShifts,
                fetchSucceeded = fetchStatus.shiftsSucceeded,
                lastSyncTime = lastSyncTime
            )
        }
        runMergeStep("hold_orders", Unit) {
            mergeRemoteHoldOrders(
                remoteHoldOrders = remoteHoldOrders,
                pruneMissingSyncedHoldOrders = fetchStatus.holdOrdersSucceeded || pruneMissingSyncedHoldOrders,
                lastSyncTime = lastSyncTime,
                tombstones = effectiveTombstones
            )
        }
        runMergeStep("transaksi", Unit) {
            mergeRemoteTransaksi(
                remoteTransaksi = remoteTransaksi,
                fetchSucceeded = fetchStatus.transaksiSucceeded,
                lastSyncTime = lastSyncTime
            )
        }
        return mergeErrors
    }

    private suspend fun mergeRemoteProfile(
        initialPengaturan: PengaturanToko,
        remoteProfile: ProfileReadDto?,
        forceOwnerNameUpdate: Boolean = false
    ) {
        if (remoteProfile == null) return
        val remoteStoreRaw = remoteProfile.namaToko.trim()
        val isDefaultStoreName = initialPengaturan.namaToko.isBlank() ||
            initialPengaturan.namaToko.trim().equals("Qilo", ignoreCase = true)
        val isRemoteDefaultStore = remoteStoreRaw.isBlank() ||
            remoteStoreRaw.equals("Qilo", ignoreCase = true)

        val remoteOwnerRaw = remoteProfile.namaPemilik?.trim().orEmpty()
        val localOwnerTrimmed = initialPengaturan.namaPemilik.trim()
        val isLocalDefaultOwner = localOwnerTrimmed.isBlank() ||
            localOwnerTrimmed.equals("Pemilik", ignoreCase = true)
        val isRemoteDefaultOwner = remoteOwnerRaw.isBlank() ||
            remoteOwnerRaw.equals("Pemilik", ignoreCase = true)

        val remoteUser = remoteProfile.username.trim().lowercase()
        val isRemoteNewer = remoteProfile.updatedAt > 0L &&
            (initialPengaturan.updatedAt == 0L || remoteProfile.updatedAt > initialPengaturan.updatedAt)

        val shouldUpdateStore = remoteStoreRaw.isNotBlank() &&
            ((isDefaultStoreName && !isRemoteDefaultStore) ||
                (isRemoteNewer && (!isRemoteDefaultStore || isDefaultStoreName)))
        val shouldUpdateUsername = remoteUser.isNotBlank() &&
            (initialPengaturan.username.isBlank() ||
                (isRemoteNewer && !remoteUser.equals(initialPengaturan.username.trim(), ignoreCase = true)))
        val shouldUpdateOwnerName = remoteOwnerRaw.isNotBlank() &&
            !remoteOwnerRaw.equals(localOwnerTrimmed, ignoreCase = false) &&
            if (!isRemoteDefaultOwner) {
                isRemoteNewer || isLocalDefaultOwner || forceOwnerNameUpdate
            } else {
                isLocalDefaultOwner || (forceOwnerNameUpdate && isRemoteNewer)
            }

        val remoteQrisPayload = remoteProfile.qrisStaticPayload?.trim()
        val shouldUpdateQrisPayload = !remoteQrisPayload.isNullOrBlank() &&
            initialPengaturan.qrisStaticPayload.isBlank()

        if (!isRemoteNewer && !shouldUpdateStore && !shouldUpdateUsername && !shouldUpdateOwnerName && !shouldUpdateQrisPayload) return

        val resolvedQrisPayload = when {
            remoteQrisPayload == null -> initialPengaturan.qrisStaticPayload
            isRemoteNewer -> remoteQrisPayload
            initialPengaturan.qrisStaticPayload.isBlank() -> remoteQrisPayload
            else -> initialPengaturan.qrisStaticPayload
        }

        val resolvedNamaPemilik = if (shouldUpdateOwnerName) {
            remoteOwnerRaw
        } else {
            initialPengaturan.namaPemilik
        }
        val resolvedOwnerPin = remoteProfile.ownerPin
            ?.trim()
            ?.takeIf { it.length in 5..6 && it.all { ch -> ch.isDigit() } && (isRemoteNewer || !initialPengaturan.hasOwnerPin()) }
            ?: initialPengaturan.ownerPin
        val resolvedQuestion = remoteProfile.securityQuestion
            ?.trim()
            ?.takeIf { it.isNotBlank() && (isRemoteNewer || initialPengaturan.securityQuestion.isBlank()) }
            ?: initialPengaturan.securityQuestion
        val resolvedAnswer = remoteProfile.securityAnswer
            ?.trim()
            ?.takeIf { it.isNotBlank() && (isRemoteNewer || initialPengaturan.securityAnswer.isBlank()) }
            ?: initialPengaturan.securityAnswer
        val resolvedRemoteNomorHp = (remoteProfile.nomorHp ?: remoteProfile.noTelepon)?.trim()
        val resolvedRemoteAlamat = remoteProfile.alamatDanTelepon.trim()
            .ifBlank { remoteProfile.alamatToko?.trim().orEmpty() }
        val resolvedRemoteFooter = remoteProfile.footerStruk ?: remoteProfile.catatanStruk

        // Isolasi peran aktif: activeRole & activeKaryawanNama TIDAK pernah ditimpa dari cloud
        savePengaturan(
            initialPengaturan.copy(
                namaToko = if (shouldUpdateStore) remoteStoreRaw else initialPengaturan.namaToko,
                alamatDanTelepon = if (isRemoteNewer || isDefaultStoreName) {
                    resolvedRemoteAlamat.ifBlank { initialPengaturan.alamatDanTelepon }
                } else initialPengaturan.alamatDanTelepon,
                nomorHp = if (isRemoteNewer || isDefaultStoreName) {
                    resolvedRemoteNomorHp ?: initialPengaturan.nomorHp
                } else initialPengaturan.nomorHp,
                namaPemilik = resolvedNamaPemilik,
                activeRole = initialPengaturan.activeRole,
                activeKaryawanNama = initialPengaturan.activeKaryawanNama,
                username = if (shouldUpdateUsername) remoteUser else initialPengaturan.username,
                headerTambahan = if (isRemoteNewer) remoteProfile.headerTambahan ?: initialPengaturan.headerTambahan else initialPengaturan.headerTambahan,
                footerStruk = if (isRemoteNewer) resolvedRemoteFooter ?: initialPengaturan.footerStruk else initialPengaturan.footerStruk,
                tampilkanLogo = if (isRemoteNewer) remoteProfile.tampilkanLogo ?: initialPengaturan.tampilkanLogo else initialPengaturan.tampilkanLogo,
                defaultPrinterName = if (isRemoteNewer) remoteProfile.defaultPrinterName ?: initialPengaturan.defaultPrinterName else initialPengaturan.defaultPrinterName,
                defaultPrinterAddress = if (isRemoteNewer) remoteProfile.defaultPrinterAddress ?: initialPengaturan.defaultPrinterAddress else initialPengaturan.defaultPrinterAddress,
                kitchenPrinterName = if (isRemoteNewer) remoteProfile.kitchenPrinterName ?: initialPengaturan.kitchenPrinterName else initialPengaturan.kitchenPrinterName,
                kitchenPrinterAddress = if (isRemoteNewer) remoteProfile.kitchenPrinterAddress ?: initialPengaturan.kitchenPrinterAddress else initialPengaturan.kitchenPrinterAddress,
                autoPrintStruk = if (isRemoteNewer) remoteProfile.autoPrintStruk ?: initialPengaturan.autoPrintStruk else initialPengaturan.autoPrintStruk,
                jumlahSalinanStruk = if (isRemoteNewer) (remoteProfile.jumlahSalinanStruk ?: initialPengaturan.jumlahSalinanStruk).coerceIn(1, 5) else initialPengaturan.jumlahSalinanStruk.coerceIn(1, 5),
                autoPrintTiketDapur = if (isRemoteNewer) remoteProfile.autoPrintTiketDapur ?: initialPengaturan.autoPrintTiketDapur else initialPengaturan.autoPrintTiketDapur,
                defaultKasirGrid = if (isRemoteNewer) remoteProfile.defaultKasirGrid ?: initialPengaturan.defaultKasirGrid else initialPengaturan.defaultKasirGrid,
                notifStokMenipis = if (isRemoteNewer) remoteProfile.notifStokMenipis ?: initialPengaturan.notifStokMenipis else initialPengaturan.notifStokMenipis,
                persenStokMenipis = if (isRemoteNewer) (remoteProfile.persenStokMenipis ?: initialPengaturan.persenStokMenipis).coerceIn(1, 99) else initialPengaturan.persenStokMenipis,
                themeMode = if (isRemoteNewer) remoteProfile.themeMode?.takeIf { it.isNotBlank() } ?: initialPengaturan.themeMode else initialPengaturan.themeMode,
                accentTheme = if (isRemoteNewer) remoteProfile.accentTheme?.takeIf { it.isNotBlank() } ?: initialPengaturan.accentTheme else initialPengaturan.accentTheme,
                ownerPin = resolvedOwnerPin,
                securityQuestion = resolvedQuestion,
                securityAnswer = resolvedAnswer,
                qrisStaticPayload = resolvedQrisPayload,
                pajakPersen = if (isRemoteNewer) (remoteProfile.pajakPersen ?: initialPengaturan.pajakPersen).coerceIn(0.0, 100.0) else initialPengaturan.pajakPersen,
                serviceChargePersen = if (isRemoteNewer) (remoteProfile.serviceChargePersen ?: initialPengaturan.serviceChargePersen).coerceIn(0.0, 100.0) else initialPengaturan.serviceChargePersen,
                cashRoundingStep = if (isRemoteNewer) com.example.util.CashRoundingHelper.normalizeStep(remoteProfile.cashRoundingStep ?: initialPengaturan.cashRoundingStep) else initialPengaturan.cashRoundingStep,
                cashRoundingMode = if (isRemoteNewer) com.example.util.CashRoundingMode.fromCode(remoteProfile.cashRoundingMode ?: initialPengaturan.cashRoundingMode).code else initialPengaturan.cashRoundingMode,
                shiftUseModalAwal = if (isRemoteNewer) remoteProfile.shiftUseModalAwal ?: initialPengaturan.shiftUseModalAwal else initialPengaturan.shiftUseModalAwal,
                autoSyncEnabled = if (isRemoteNewer) remoteProfile.autoSyncEnabled ?: initialPengaturan.autoSyncEnabled else initialPengaturan.autoSyncEnabled,
                backupFolderUri = if (isRemoteNewer) remoteProfile.backupFolderUri ?: initialPengaturan.backupFolderUri else initialPengaturan.backupFolderUri,
                backupFolderLabel = if (isRemoteNewer) remoteProfile.backupFolderLabel ?: initialPengaturan.backupFolderLabel else initialPengaturan.backupFolderLabel,
                lastBackupAt = maxOf(initialPengaturan.lastBackupAt, remoteProfile.lastBackupAt ?: 0L),
                updatedAt = maxOf(initialPengaturan.updatedAt, remoteProfile.updatedAt)
            )
        )
    }

    private suspend fun mergeRemoteKaryawan(
        remoteKaryawan: List<KaryawanSyncDto>,
        fetchSucceeded: Boolean,
        lastSyncTime: Long,
        tombstones: List<SyncDeleteTombstone>
    ) {
        val filteredRemote = remoteKaryawan.filterNot { remote ->
            SyncDeleteTombstoneStore.matchesKaryawan(tombstones, remote)
        }
        val localKaryawan = karyawanDao.getAllKaryawanOnce()

        if (fetchSucceeded && lastSyncTime > 0L) {
            for (local in localKaryawan) {
                if (local.updatedAt in 1L..lastSyncTime) {
                    val stillInCloud = filteredRemote.any { remote ->
                        (remote.localId > 0L && remote.localId == local.id) ||
                            remote.nama.trim().equals(local.nama.trim(), ignoreCase = true)
                    }
                    if (!stillInCloud) {
                        karyawanDao.deleteKaryawan(local)
                    }
                }
            }
        }

        if (filteredRemote.isEmpty()) return
        val currentLocal = karyawanDao.getAllKaryawanOnce()
        val localById = currentLocal.associateBy { it.id }.toMutableMap()
        val localByName = currentLocal.associateBy { it.nama.trim().lowercase() }.toMutableMap()

        filteredRemote.forEach { remote ->
            val cleanName = remote.nama.trim()
            val cleanPin = remote.pin.filter { it.isDigit() }
            if (cleanName.isBlank() || cleanPin.length !in 4..6) return@forEach
            val matched = (if (remote.localId > 0L) localById[remote.localId] else null)
                ?: localByName[cleanName.lowercase()]
            if (matched != null) {
                if (remote.updatedAt > matched.updatedAt || matched.updatedAt == 0L) {
                    val updated = matched.copy(
                        nama = cleanName,
                        pin = cleanPin,
                        isActive = remote.isActive,
                        updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                    karyawanDao.updateKaryawan(updated)
                    localById[updated.id] = updated
                    localByName[cleanName.lowercase()] = updated
                }
            } else {
                val newEntity = Karyawan(
                    nama = cleanName,
                    pin = cleanPin,
                    isActive = remote.isActive,
                    updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                )
                val insertedId = karyawanDao.insertKaryawan(newEntity)
                val saved = newEntity.copy(id = insertedId)
                localById[insertedId] = saved
                localByName[cleanName.lowercase()] = saved
            }
        }
    }

    private suspend fun mergeRemoteKategori(
        remoteKategori: List<KategoriSyncDto>,
        forceMasterOverwrite: Boolean,
        fetchSucceeded: Boolean,
        lastSyncTime: Long,
        tombstones: List<SyncDeleteTombstone>
    ): MutableSet<String> {
        val filteredRemote = remoteKategori.filterNot { remote ->
            SyncDeleteTombstoneStore.matchesKategori(tombstones, remote)
        }
        val initialLocalKats = kategoriDao.getAllKategoriOnce()

        if (fetchSucceeded && lastSyncTime > 0L) {
            for (local in initialLocalKats) {
                if (local.updatedAt in 1L..lastSyncTime) {
                    val stillInCloud = filteredRemote.any { remote ->
                        (remote.localId > 0L && remote.localId == local.id) ||
                            remote.nama.trim().equals(local.nama.trim(), ignoreCase = true)
                    }
                    if (!stillInCloud) {
                        kategoriDao.deleteKategori(local)
                    }
                }
            }
        }

        val localKatsNow = kategoriDao.getAllKategoriOnce()
        val localKatById = localKatsNow.associateBy { it.id }.toMutableMap()
        val localKatByName = localKatsNow.associateBy { it.nama.trim().lowercase() }.toMutableMap()
        val existingCategories = localKatsNow
            .map { it.nama.trim().lowercase() }
            .toMutableSet()

        filteredRemote
            .sortedWith(compareBy<KategoriSyncDto> { it.urutan }.thenBy { it.nama.lowercase() })
            .forEach { remoteKat ->
                val cleanKat = remoteKat.nama.trim()
                if (cleanKat.isBlank()) return@forEach
                val matchedKat = (if (remoteKat.localId > 0L) localKatById[remoteKat.localId] else null)
                    ?: localKatByName[cleanKat.lowercase()]
                if (matchedKat != null) {
                    val isRemoteNewer = forceMasterOverwrite ||
                        (remoteKat.updatedAt > 0L && (matchedKat.updatedAt == 0L || remoteKat.updatedAt > matchedKat.updatedAt))
                    val targetUrutan = if (remoteKat.urutan > 0) remoteKat.urutan else matchedKat.urutan
                    val hasChanges = !matchedKat.nama.trim().equals(cleanKat, ignoreCase = false) ||
                        matchedKat.urutan != targetUrutan
                    if (isRemoteNewer && hasChanges) {
                        val updatedKat = matchedKat.copy(
                            nama = cleanKat,
                            urutan = targetUrutan,
                            updatedAt = remoteKat.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                        )
                        kategoriDao.updateKategori(updatedKat)
                        localKatById[updatedKat.id] = updatedKat
                        localKatByName[cleanKat.lowercase()] = updatedKat
                    }
                } else {
                    val nextOrder = if (remoteKat.urutan > 0) remoteKat.urutan else ((kategoriDao.getMaxUrutan() ?: -1) + 1)
                    val newKat = Kategori(
                        nama = cleanKat,
                        urutan = nextOrder,
                        updatedAt = remoteKat.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                    val insertedId = kategoriDao.insertKategori(newKat)
                    val savedKat = newKat.copy(id = insertedId)
                    localKatById[insertedId] = savedKat
                    localKatByName[cleanKat.lowercase()] = savedKat
                    existingCategories.add(cleanKat.lowercase())
                }
            }
        return existingCategories
    }

    private suspend fun mergeRemoteBahan(
        remoteBahan: List<BahanBakuSyncDto>,
        forceMasterOverwrite: Boolean,
        fetchSucceeded: Boolean,
        lastSyncTime: Long,
        tombstones: List<SyncDeleteTombstone>,
        allowCloudBatasMinimumWhenSynced: Boolean = false
    ): Map<String, Long> {
        val activeUserId = cachedCloudUserId
        val filteredRemote = remoteBahan.filterNot { remote ->
            SyncDeleteTombstoneStore.matchesBahan(tombstones, remote)
        }
        val initialLocalBahan = bahanBakuDao.getAllBahanOnce()

        if (fetchSucceeded && lastSyncTime > 0L) {
            for (local in initialLocalBahan) {
                if (!isBahanPendingPush(local.id, activeUserId) && local.updatedAt in 1L..lastSyncTime) {
                    val stillInCloud = filteredRemote.any { remote ->
                        (remote.localId > 0L && remote.localId == local.id) ||
                            remote.nama.trim().equals(local.nama.trim(), ignoreCase = true)
                    }
                    if (!stillInCloud) {
                        bahanBakuDao.deleteBahan(local)
                    }
                }
            }
        }

        val localBahan = bahanBakuDao.getAllBahanOnce()
        val localBahanById = localBahan.associateBy { it.id }.toMutableMap()
        val localBahanByName = localBahan.associateBy { it.nama.trim().lowercase() }.toMutableMap()
        val remoteBahanIdToLocalId = mutableMapOf<String, Long>()

        filteredRemote.forEach { remote ->
            val cleanName = remote.nama.trim()
            if (cleanName.isBlank()) return@forEach
            val resolvedHargaModal = if (remote.hargaModalPerSatuan > 0.0) {
                remote.hargaModalPerSatuan
            } else {
                remote.hargaModalSatuan.toDouble()
            }
            val remoteBatasMinimum = remote.resolvedBatasMinimum()
            val matched = (if (remote.localId > 0L) localBahanById[remote.localId] else null)
                ?: localBahanByName[cleanName.lowercase()]
            val localId = if (matched != null) {
                val isPendingLocalPush = isBahanPendingPush(matched.id, activeUserId)
                val isUnuploadedLocalPositive = matched.updatedAt > 0L &&
                    matched.stok > 0.0 &&
                    (lastSyncTime == 0L || matched.updatedAt > lastSyncTime || matched.updatedAt >= remote.updatedAt)
                val hasUnsyncedLocalEdit = isPendingLocalPush ||
                    (!forceMasterOverwrite && lastSyncTime > 0L && matched.updatedAt > lastSyncTime)
                val isStaleZeroOverwrite = !forceMasterOverwrite &&
                    (hasUnsyncedLocalEdit || isUnuploadedLocalPositive) &&
                    remote.stok <= 0.0 &&
                    matched.stok > 0.0
                val isRemoteNewer = when {
                    forceMasterOverwrite -> true
                    isPendingLocalPush -> false
                    isStaleZeroOverwrite -> false
                    remote.updatedAt <= 0L -> false
                    matched.updatedAt == 0L -> true
                    hasUnsyncedLocalEdit -> remote.updatedAt > matched.updatedAt + 30_000L
                    else -> remote.updatedAt > matched.updatedAt
                }
                val normalizedMatchedSatuan = com.example.data.local.entity.BahanSatuan.normalize(matched.satuan)
                val resolvedRemoteSatuan = if (remote.satuan.isBlank()) {
                    normalizedMatchedSatuan
                } else {
                    remote.resolvedSatuan(fallback = normalizedMatchedSatuan)
                }
                val hasBatasMinDiff = remote.hasExplicitBatasMinimum() &&
                    abs(matched.batasMinimum - remoteBatasMinimum) > 1e-6
                val hasSatuanDiff = resolvedRemoteSatuan != matched.satuan
                val canApplyCloudMetadata = !isRemoteNewer &&
                    !isPendingLocalPush &&
                    (lastSyncTime > 0L || allowCloudBatasMinimumWhenSynced) &&
                    (hasBatasMinDiff || hasSatuanDiff) &&
                    (matched.updatedAt <= lastSyncTime || remote.updatedAt > matched.updatedAt || allowCloudBatasMinimumWhenSynced)
                if (isRemoteNewer) {
                    val nameConflict = localBahanByName[cleanName.lowercase()]?.takeIf { it.id != matched.id }
                    val targetName = if (nameConflict == null) cleanName else matched.nama
                    val resolvedPakaiKemasan = remote.pakaiKemasan ?: matched.pakaiKemasan
                    val resolvedNamaKemasan = remote.namaKemasan?.trim()?.takeIf { it.isNotBlank() }
                        ?: matched.namaKemasan.ifBlank { "Kemasan" }
                    val resolvedIsiKemasan = remote.isiPerKemasan?.takeIf { it > 0.0 }
                        ?: matched.isiPerKemasan.takeIf { it > 0.0 }
                        ?: 1.0
                    val resolvedKategori = com.example.data.local.entity.BahanKategori.normalize(
                        remote.kategori.takeIf { it.isNotBlank() } ?: matched.kategori
                    )
                    val updated = matched.copy(
                        nama = targetName,
                        satuan = resolvedRemoteSatuan,
                        stok = remote.stok,
                        hargaModalPerSatuan = resolvedHargaModal,
                        batasMinimum = remoteBatasMinimum,
                        pakaiKemasan = resolvedPakaiKemasan,
                        namaKemasan = resolvedNamaKemasan,
                        isiPerKemasan = if (resolvedPakaiKemasan) resolvedIsiKemasan else 1.0,
                        kategori = resolvedKategori,
                        updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                    bahanBakuDao.updateBahan(updated)
                    localBahanById[updated.id] = updated
                    localBahanByName[updated.nama.trim().lowercase()] = updated
                } else if (canApplyCloudMetadata) {
                    val updated = matched.copy(
                        satuan = if (hasSatuanDiff) resolvedRemoteSatuan else matched.satuan,
                        batasMinimum = if (hasBatasMinDiff) remoteBatasMinimum else matched.batasMinimum,
                        updatedAt = maxOf(matched.updatedAt, remote.updatedAt)
                    )
                    bahanBakuDao.updateBahan(updated)
                    localBahanById[updated.id] = updated
                    localBahanByName[updated.nama.trim().lowercase()] = updated
                }
                matched.id
            } else {
                val resolvedPakaiKemasan = remote.pakaiKemasan ?: false
                val resolvedNamaKemasan = remote.namaKemasan?.trim()?.takeIf { it.isNotBlank() } ?: "Kemasan"
                val resolvedIsiKemasan = if (resolvedPakaiKemasan) {
                    remote.isiPerKemasan?.takeIf { it > 0.0 } ?: 1.0
                } else {
                    1.0
                }
                val newEntity = BahanBaku(
                    nama = cleanName,
                    satuan = remote.resolvedSatuan(),
                    stok = remote.stok,
                    hargaModalPerSatuan = resolvedHargaModal,
                    batasMinimum = remoteBatasMinimum,
                    pakaiKemasan = resolvedPakaiKemasan,
                    namaKemasan = resolvedNamaKemasan,
                    isiPerKemasan = resolvedIsiKemasan,
                    kategori = com.example.data.local.entity.BahanKategori.normalize(remote.kategori),
                    updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                )
                val insertedId = bahanBakuDao.insertBahan(newEntity)
                val saved = newEntity.copy(id = insertedId)
                localBahanById[insertedId] = saved
                localBahanByName[cleanName.lowercase()] = saved
                insertedId
            }
            if (remote.id.isNotBlank()) {
                remoteBahanIdToLocalId[remote.id] = localId
            }
        }
        return remoteBahanIdToLocalId
    }

    private suspend fun mergeRemoteMenus(
        remoteMenus: List<MenuSyncDto>,
        remoteResep: List<ResepMenuSyncDto>,
        existingCategories: MutableSet<String>,
        forceMasterOverwrite: Boolean,
        fetchSucceeded: Boolean,
        lastSyncTime: Long,
        tombstones: List<SyncDeleteTombstone>,
        allowCloudAvailabilityWhenSynced: Boolean = false
    ): Pair<Map<String, Long>, Set<Long>> {
        val activeUserId = cachedCloudUserId
        val filteredRemote = remoteMenus.filterNot { remote ->
            SyncDeleteTombstoneStore.matchesMenu(tombstones, remote)
        }
        val remoteAllIdentityKeys = buildSet {
            filteredRemote.forEach { remote ->
                remote.cloudId.trim().takeIf { it.isNotBlank() }?.let { add(it.lowercase()) }
                remote.id.trim().takeIf { it.isNotBlank() }?.let { add(it.lowercase()) }
            }
        }
        val initialLocalMenus = menuDao.getAllMenusOnce()

        if (fetchSucceeded && lastSyncTime > 0L) {
            for (local in initialLocalMenus) {
                if (!isMenuPendingPush(local.id, activeUserId) && local.updatedAt in 1L..lastSyncTime) {
                    val localCloudKey = local.cloudId.trim()
                    val stillInCloud = filteredRemote.any { remote ->
                        val remoteCloud = remote.cloudId.trim()
                        val remoteId = remote.id.trim()
                        val cloudMatch = localCloudKey.isNotBlank() && (
                            (remoteCloud.isNotBlank() && remoteCloud.equals(localCloudKey, ignoreCase = true)) ||
                                (remoteId.isNotBlank() && remoteId.equals(localCloudKey, ignoreCase = true))
                            )
                        val localIdMatch = remote.localId > 0L && remote.localId == local.id &&
                            (localCloudKey.isBlank() || localCloudKey.lowercase() !in remoteAllIdentityKeys)
                        cloudMatch || localIdMatch || remote.nama.trim().equals(local.nama.trim(), ignoreCase = true)
                    }
                    if (!stillInCloud) {
                        menuDao.deleteResepMenuByMenuId(local.id)
                        menuDao.deleteMenuAddOnRefsByMenuId(local.id)
                        menuDao.deleteMenu(local)
                    }
                }
            }
        }

        val remoteMenuIdsWithRecipe = remoteResep
            .filter { it.menuId.isNotBlank() && it.jumlahPakai > 0.0 }
            .map { it.menuId }
            .toSet()

        val localMenus = menuDao.getAllMenusOnce()
        val localMenuByCloudId = localMenus
            .filter { it.cloudId.isNotBlank() }
            .associateBy { it.cloudId.trim().lowercase() }
            .toMutableMap()
        val localMenuById = localMenus.associateBy { it.id }.toMutableMap()
        val localMenuByName = localMenus.associateBy { it.nama.trim().lowercase() }.toMutableMap()
        val claimedLocalMenuIds = mutableSetOf<Long>()
        val remoteMenuIdToLocalId = mutableMapOf<String, Long>()
        val updatedOrInsertedMenuIds = mutableSetOf<Long>()

        filteredRemote.forEach { remote ->
            val cleanName = remote.nama.trim()
            if (cleanName.isBlank()) return@forEach
            val cleanKategori = remote.kategori.trim().ifBlank { "Kopi" }
            if (!existingCategories.contains(cleanKategori.lowercase())) {
                kategoriDao.addKategori(cleanKategori)
                existingCategories.add(cleanKategori.lowercase())
            }
            val hasRemoteRecipe = remote.id.isNotBlank() && remote.id in remoteMenuIdsWithRecipe
            val effectiveIsProdukJadi = remote.resolvedIsProdukJadi(hasRemoteRecipe)
            val remoteStokLangsung = remote.resolvedStokLangsung()
            val remoteStokMinLangsung = remote.resolvedStokMinimumLangsung()
            val resolvedHpp = remote.resolvedHargaModal(effectiveIsProdukJadi)
            val rCloudKey = remote.cloudId.trim().lowercase()
            val rIdKey = remote.id.trim().lowercase()
            val effectiveRemoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }

            val matched = (rCloudKey.takeIf { it.isNotBlank() }?.let { localMenuByCloudId[it] })
                ?: (rIdKey.takeIf { it.isNotBlank() }?.let { localMenuByCloudId[it] })
                ?: (if (remote.localId > 0L) {
                    localMenuById[remote.localId]?.takeIf { candidate ->
                        val cCloud = candidate.cloudId.trim().lowercase()
                        candidate.id !in claimedLocalMenuIds &&
                            (cCloud.isBlank() ||
                                cCloud == rCloudKey ||
                                cCloud == rIdKey ||
                                cCloud !in remoteAllIdentityKeys)
                    }
                } else null)
                ?: localMenuByName[cleanName.lowercase()]?.takeIf { candidate ->
                    val cCloud = candidate.cloudId.trim().lowercase()
                    candidate.id !in claimedLocalMenuIds &&
                        (cCloud.isBlank() ||
                            cCloud == rCloudKey ||
                            cCloud == rIdKey ||
                            cCloud !in remoteAllIdentityKeys)
                }

            val localId = if (matched != null) {
                claimedLocalMenuIds.add(matched.id)
                val targetCloudId = when {
                    effectiveRemoteCloudId.isNotBlank() &&
                        (matched.cloudId.isBlank() ||
                            matched.cloudId.equals(effectiveRemoteCloudId, ignoreCase = true) ||
                            matched.cloudId.trim().lowercase() !in remoteAllIdentityKeys) -> effectiveRemoteCloudId
                    else -> matched.cloudId.trim().ifBlank { UUID.randomUUID().toString() }
                }
                val isPendingLocalPush = isMenuPendingPush(matched.id, activeUserId)
                val isUnuploadedLocalPositive = matched.updatedAt > 0L &&
                    matched.isProdukJadi &&
                    matched.stokLangsung > 0.0 &&
                    (lastSyncTime == 0L || matched.updatedAt > lastSyncTime || matched.updatedAt >= remote.updatedAt)
                val hasUnsyncedLocalEdit = isPendingLocalPush ||
                    (!forceMasterOverwrite && lastSyncTime > 0L && matched.updatedAt > lastSyncTime)
                val isStaleZeroOverwrite = !forceMasterOverwrite &&
                    (hasUnsyncedLocalEdit || isUnuploadedLocalPositive) &&
                    matched.isProdukJadi &&
                    remoteStokLangsung <= 0.0 &&
                    matched.stokLangsung > 0.0
                val isRemoteNewer = when {
                    forceMasterOverwrite -> true
                    isPendingLocalPush -> false
                    isStaleZeroOverwrite -> false
                    remote.updatedAt <= 0L -> false
                    matched.updatedAt == 0L -> true
                    hasUnsyncedLocalEdit -> remote.updatedAt > matched.updatedAt + 30_000L
                    else -> remote.updatedAt > matched.updatedAt
                }
                val resolvedUpdatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                val targetHpp = if (effectiveIsProdukJadi) resolvedHpp else matched.hppLangsung
                val hasContentDiff = !matched.nama.trim().equals(cleanName, ignoreCase = false) ||
                    !matched.kategori.trim().equals(cleanKategori, ignoreCase = false) ||
                    matched.hargaJual != remote.hargaJual ||
                    matched.isActive != remote.isActive ||
                    matched.isAvailable != remote.isAvailable ||
                    matched.hasAddOn != remote.hasAddOn ||
                    matched.isProdukJadi != effectiveIsProdukJadi ||
                    abs(matched.stokLangsung - remoteStokLangsung) > 1e-6 ||
                    abs(matched.stokMinimumLangsung - remoteStokMinLangsung) > 1e-6 ||
                    matched.hppLangsung != targetHpp
                val hasAvailabilityDiff = matched.isAvailable != remote.isAvailable
                val canApplyCloudAvailability = !isRemoteNewer &&
                    !isPendingLocalPush &&
                    hasAvailabilityDiff &&
                    (lastSyncTime > 0L || allowCloudAvailabilityWhenSynced) &&
                    (matched.updatedAt <= lastSyncTime || remote.updatedAt > matched.updatedAt || allowCloudAvailabilityWhenSynced)
                val needsCloudIdAdopt = !matched.cloudId.equals(targetCloudId, ignoreCase = false)

                if (isRemoteNewer && (hasContentDiff || needsCloudIdAdopt)) {
                    val updatedEntity = matched.copy(
                        cloudId = targetCloudId,
                        nama = cleanName,
                        kategori = cleanKategori,
                        hargaJual = remote.hargaJual,
                        isActive = remote.isActive,
                        isAvailable = remote.isAvailable,
                        hasAddOn = remote.hasAddOn,
                        isProdukJadi = effectiveIsProdukJadi,
                        stokLangsung = remoteStokLangsung,
                        stokMinimumLangsung = remoteStokMinLangsung,
                        hppLangsung = targetHpp,
                        updatedAt = resolvedUpdatedAt
                    )
                    menuDao.updateMenu(updatedEntity)
                    localMenuById[updatedEntity.id] = updatedEntity
                    localMenuByCloudId[targetCloudId.lowercase()] = updatedEntity
                    localMenuByName[cleanName.lowercase()] = updatedEntity
                    updatedOrInsertedMenuIds.add(matched.id)
                } else if (canApplyCloudAvailability) {
                    val updatedEntity = matched.copy(
                        cloudId = targetCloudId,
                        isAvailable = remote.isAvailable,
                        updatedAt = maxOf(matched.updatedAt, remote.updatedAt)
                    )
                    menuDao.updateMenu(updatedEntity)
                    localMenuById[updatedEntity.id] = updatedEntity
                    localMenuByCloudId[targetCloudId.lowercase()] = updatedEntity
                    localMenuByName[cleanName.lowercase()] = updatedEntity
                    updatedOrInsertedMenuIds.add(matched.id)
                } else if (needsCloudIdAdopt) {
                    menuDao.updateMenuCloudId(matched.id, targetCloudId)
                    val adoptedEntity = matched.copy(cloudId = targetCloudId)
                    localMenuById[adoptedEntity.id] = adoptedEntity
                    localMenuByCloudId[targetCloudId.lowercase()] = adoptedEntity
                }
                matched.id
            } else {
                val newCloudId = effectiveRemoteCloudId.ifBlank { UUID.randomUUID().toString() }
                val newEntity = Menu(
                    cloudId = newCloudId,
                    nama = cleanName,
                    kategori = cleanKategori,
                    hargaJual = remote.hargaJual,
                    isActive = remote.isActive,
                    isAvailable = remote.isAvailable,
                    hasAddOn = remote.hasAddOn,
                    isProdukJadi = effectiveIsProdukJadi,
                    stokLangsung = remoteStokLangsung,
                    stokMinimumLangsung = remoteStokMinLangsung,
                    hppLangsung = if (effectiveIsProdukJadi) resolvedHpp else 0L,
                    updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                )
                val insertedId = menuDao.insertMenu(newEntity)
                val savedEntity = newEntity.copy(id = insertedId)
                claimedLocalMenuIds.add(insertedId)
                localMenuById[insertedId] = savedEntity
                localMenuByCloudId[newCloudId.lowercase()] = savedEntity
                localMenuByName[cleanName.lowercase()] = savedEntity
                updatedOrInsertedMenuIds.add(insertedId)
                insertedId
            }
            if (remote.id.isNotBlank()) {
                remoteMenuIdToLocalId[remote.id] = localId
            }
        }
        return remoteMenuIdToLocalId to updatedOrInsertedMenuIds
    }

    fun shouldIgnoreIncomingMenuRealtime(
        local: Menu?,
        remote: MenuSyncDto,
        userId: String = cachedCloudUserId
    ): Boolean {
        if (local == null) return false
        if (isMenuUploading(local.id)) return true
        if (isMenuPendingPush(local.id, userId)) return true
        val pendingTs = PendingSyncStore.getPendingUpdatedAt(
            userId = resolveCloudUserId(userId),
            table = PendingSyncStore.TABLE_MENUS,
            localId = local.id,
            cloudId = local.cloudId
        ) ?: 0L
        val effectiveLocalTs = maxOf(local.updatedAt, pendingTs)
        val isAvailabilityOnlyChanged = pendingTs == 0L &&
            local.isAvailable != remote.isAvailable &&
            abs(local.stokLangsung - remote.resolvedStokLangsung()) <= 1e-6 &&
            local.hargaJual == remote.hargaJual &&
            local.nama.trim().equals(remote.nama.trim(), ignoreCase = true) &&
            (remote.updatedAt <= 0L || remote.updatedAt >= local.updatedAt)
        if (isAvailabilityOnlyChanged) return false
        if (remote.updatedAt <= 0L) return true
        if (effectiveLocalTs >= remote.updatedAt) return true
        return false
    }

    suspend fun handleRealtimeMenuUpdate(
        remote: MenuSyncDto,
        hasRemoteRecipe: Boolean = false
    ): Boolean {
        val cleanName = remote.nama.trim()
        if (cleanName.isBlank()) return false
        val pengaturan = getPengaturanOnce()
        val tombstones = if (isCloudLinkedUserId(pengaturan.userId)) {
            SyncDeleteTombstoneStore.getTombstones(pengaturan.userId)
        } else emptyList()
        if (SyncDeleteTombstoneStore.matchesMenu(tombstones, remote)) return false

        val localMenus = menuDao.getAllMenusOnce()
        val rCloudKey = remote.cloudId.trim().lowercase()
        val rIdKey = remote.id.trim().lowercase()
        val matched = localMenus.firstOrNull { candidate ->
            val cCloud = candidate.cloudId.trim().lowercase()
            (rCloudKey.isNotBlank() && cCloud == rCloudKey) ||
                (rIdKey.isNotBlank() && cCloud == rIdKey) ||
                (remote.localId > 0L && candidate.id == remote.localId) ||
                candidate.nama.trim().equals(cleanName, ignoreCase = true)
        }
        if (shouldIgnoreIncomingMenuRealtime(matched, remote, pengaturan.userId)) {
            if (matched != null && isAutoSyncEligible(pengaturan) && !isMenuUploading(matched.id)) {
                syncScope.launch {
                    SupabaseManager.pushMenuWithResep(
                        repository = this@PosRepository,
                        userId = pengaturan.userId,
                        menuId = matched.id
                    )
                }
            }
            return false
        }
        val cleanKategori = remote.kategori.trim().ifBlank { "Kopi" }
        val existingCats = kategoriDao.getAllKategoriOnce().map { it.nama.trim().lowercase() }.toMutableSet()
        mergeRemoteMenus(
            remoteMenus = listOf(remote),
            remoteResep = if (hasRemoteRecipe && remote.id.isNotBlank()) {
                listOf(ResepMenuSyncDto(menuId = remote.id, jumlahPakai = 1.0))
            } else emptyList(),
            existingCategories = existingCats,
            forceMasterOverwrite = false,
            fetchSucceeded = false,
            lastSyncTime = pengaturan.lastSyncTime,
            tombstones = tombstones,
            allowCloudAvailabilityWhenSynced = true
        )
        return true
    }

    fun shouldIgnoreIncomingBahanRealtime(
        local: BahanBaku?,
        remote: BahanBakuSyncDto,
        userId: String = cachedCloudUserId
    ): Boolean {
        if (local == null) return false
        if (isBahanUploading(local.id)) return true
        if (isBahanPendingPush(local.id, userId)) return true
        val pendingTs = PendingSyncStore.getPendingUpdatedAt(
            userId = resolveCloudUserId(userId),
            table = PendingSyncStore.TABLE_BAHAN,
            localId = local.id
        ) ?: 0L
        val effectiveLocalTs = maxOf(local.updatedAt, pendingTs)
        val normalizedLocalSatuan = com.example.data.local.entity.BahanSatuan.normalize(local.satuan)
        val resolvedRemoteSatuan = if (remote.satuan.isBlank()) {
            normalizedLocalSatuan
        } else {
            remote.resolvedSatuan(fallback = normalizedLocalSatuan)
        }
        val isSatuanChanged = resolvedRemoteSatuan != local.satuan
        val isBatasMinimumChanged = remote.hasExplicitBatasMinimum() &&
            abs(local.batasMinimum - remote.resolvedBatasMinimum()) > 1e-6
        val isOnlyMetadataChanged = pendingTs == 0L &&
            (isSatuanChanged || isBatasMinimumChanged) &&
            abs(local.stok - remote.stok) <= 1e-6 &&
            (remote.updatedAt <= 0L || remote.updatedAt >= local.updatedAt)
        if (isOnlyMetadataChanged) return false
        if (remote.updatedAt <= 0L) return true
        if (effectiveLocalTs >= remote.updatedAt) return true
        return false
    }

    suspend fun handleRealtimeBahanUpdate(remote: BahanBakuSyncDto): Boolean {
        val cleanName = remote.nama.trim()
        if (cleanName.isBlank()) return false
        val pengaturan = getPengaturanOnce()
        val tombstones = if (isCloudLinkedUserId(pengaturan.userId)) {
            SyncDeleteTombstoneStore.getTombstones(pengaturan.userId)
        } else emptyList()
        if (SyncDeleteTombstoneStore.matchesBahan(tombstones, remote)) return false

        val localBahan = bahanBakuDao.getAllBahanOnce()
        val matched = (if (remote.localId > 0L) localBahan.firstOrNull { it.id == remote.localId } else null)
            ?: localBahan.firstOrNull { it.nama.trim().equals(cleanName, ignoreCase = true) }
        if (shouldIgnoreIncomingBahanRealtime(matched, remote, pengaturan.userId)) {
            if (matched != null && isAutoSyncEligible(pengaturan) && !isBahanUploading(matched.id)) {
                syncScope.launch {
                    SupabaseManager.pushBahanStock(pengaturan.userId, listOf(matched), repository = this@PosRepository)
                }
            }
            return false
        }
        mergeRemoteBahan(
            remoteBahan = listOf(remote),
            forceMasterOverwrite = false,
            fetchSucceeded = false,
            lastSyncTime = pengaturan.lastSyncTime,
            tombstones = tombstones,
            allowCloudBatasMinimumWhenSynced = true
        )
        return true
    }

    private suspend fun mergeRemoteAddOns(
        remoteAddOns: List<AddOnSyncDto>,
        forceMasterOverwrite: Boolean,
        fetchSucceeded: Boolean,
        lastSyncTime: Long,
        tombstones: List<SyncDeleteTombstone>
    ): Pair<Map<String, Long>, Set<Long>> {
        val filteredRemote = remoteAddOns.filterNot { remote ->
            SyncDeleteTombstoneStore.matchesAddOn(tombstones, remote)
        }
        val initialLocalAddOns = menuDao.getAllAddOnsOnce()

        if (fetchSucceeded && lastSyncTime > 0L) {
            for (local in initialLocalAddOns) {
                if (local.updatedAt in 1L..lastSyncTime) {
                    val stillInCloud = filteredRemote.any { remote ->
                        (remote.localId > 0L && remote.localId == local.id) ||
                            remote.nama.trim().equals(local.nama.trim(), ignoreCase = true)
                    }
                    if (!stillInCloud) {
                        menuDao.deleteResepAddOnByAddOnId(local.id)
                        menuDao.deleteMenuAddOnRefsByAddOnId(local.id)
                        menuDao.deleteAddOn(local)
                    }
                }
            }
        }

        val localAddOns = menuDao.getAllAddOnsOnce()
        val localAddOnById = localAddOns.associateBy { it.id }.toMutableMap()
        val localAddOnByName = localAddOns.associateBy { it.nama.trim().lowercase() }.toMutableMap()
        val remoteAddOnIdToLocalId = mutableMapOf<String, Long>()
        val updatedOrInsertedAddOnIds = mutableSetOf<Long>()

        filteredRemote.forEach { remote ->
            val cleanName = remote.nama.trim()
            if (cleanName.isBlank()) return@forEach
            val remoteActive = remote.resolvedIsActive()
            val matched = (if (remote.localId > 0L) localAddOnById[remote.localId] else null)
                ?: localAddOnByName[cleanName.lowercase()]
            val localId = if (matched != null) {
                val isRemoteNewer = forceMasterOverwrite ||
                    (remote.updatedAt > 0L && (matched.updatedAt == 0L || remote.updatedAt > matched.updatedAt))
                val isLocalDifferent = !matched.nama.trim().equals(cleanName, ignoreCase = false) ||
                    matched.hargaTambahan != remote.hargaTambahan ||
                    matched.isActive != remoteActive
                if (isRemoteNewer && isLocalDifferent) {
                    val updated = matched.copy(
                        nama = cleanName,
                        hargaTambahan = remote.hargaTambahan,
                        isActive = remoteActive,
                        updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                    menuDao.updateAddOn(updated)
                    localAddOnById[updated.id] = updated
                    localAddOnByName[cleanName.lowercase()] = updated
                    updatedOrInsertedAddOnIds.add(matched.id)
                }
                matched.id
            } else {
                val newAddOn = AddOn(
                    nama = cleanName,
                    hargaTambahan = remote.hargaTambahan,
                    isActive = remoteActive,
                    updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                )
                val insertedId = menuDao.insertAddOn(newAddOn)
                val saved = newAddOn.copy(id = insertedId)
                localAddOnById[insertedId] = saved
                localAddOnByName[cleanName.lowercase()] = saved
                updatedOrInsertedAddOnIds.add(insertedId)
                insertedId
            }
            if (remote.id.isNotBlank()) {
                remoteAddOnIdToLocalId[remote.id] = localId
            }
        }
        return remoteAddOnIdToLocalId to updatedOrInsertedAddOnIds
    }

    private suspend fun mergeRemoteRecipesAndCrossRefs(
        remoteResep: List<ResepMenuSyncDto>,
        remoteResepAddOn: List<ResepAddOnSyncDto>,
        remoteMenuAddOnRefs: List<MenuAddOnCrossRefSyncDto>,
        masterMaps: MergedMasterMaps,
        lastSyncTime: Long,
        fetchStatus: CloudFetchStatus
    ) {
        if (remoteResep.isNotEmpty() || (fetchStatus.resepMenuSucceeded && lastSyncTime > 0L)) {
            val allLocalMenusWithResep = menuDao.getAllMenusWithResepOnce()
            val localMenuWithResepById = allLocalMenusWithResep.associateBy { it.menu.id }
            val localBahanIds = bahanBakuDao.getAllBahanOnce().map { it.id }.toSet()

            val groupedByLocalMenu = linkedMapOf<Long, MutableMap<Long, Double>>()
            for (row in remoteResep) {
                if (row.jumlahPakai <= 0.0) continue
                val localMenuId = masterMaps.remoteMenuIdToLocalId[row.menuId]
                    ?: row.menuId.toLongOrNull()?.takeIf { it in localMenuWithResepById }
                    ?: continue
                val localBahanId = masterMaps.remoteBahanIdToLocalId[row.bahanBakuId]
                    ?: row.bahanBakuId.toLongOrNull()?.takeIf { it in localBahanIds }
                    ?: continue
                val ingredientMap = groupedByLocalMenu.getOrPut(localMenuId) { linkedMapOf() }
                ingredientMap[localBahanId] = row.jumlahPakai
            }

            for ((localMenuId, ingredientMap) in groupedByLocalMenu) {
                if (ingredientMap.isEmpty()) continue
                val existingMenuWithResep = localMenuWithResepById[localMenuId] ?: continue
                val localMenu = existingMenuWithResep.menu
                val isLocalUnchangedSinceSync = lastSyncTime > 0L && localMenu.updatedAt in 1L..lastSyncTime
                val isPendingMenuPush = isMenuPendingPush(localMenuId)
                val shouldApplyRemoteResep = !isPendingMenuPush && (
                    localMenuId in masterMaps.updatedOrInsertedMenuIds ||
                        isLocalUnchangedSinceSync ||
                        (!localMenu.isProdukJadi && existingMenuWithResep.resepList.isEmpty())
                    )

                if (shouldApplyRemoteResep) {
                    if (localMenu.isProdukJadi) {
                        menuDao.updateMenu(localMenu.copy(isProdukJadi = false))
                    }
                    menuDao.deleteResepMenuByMenuId(localMenuId)
                    val entities = ingredientMap.entries.map { (bahanId, qty) ->
                        ResepMenu(menuId = localMenuId, bahanId = bahanId, jumlahPakai = qty)
                    }
                    menuDao.insertResepMenu(entities)
                }
            }

            if (fetchStatus.resepMenuSucceeded) {
                for (existingMenuWithResep in allLocalMenusWithResep) {
                    val localMenu = existingMenuWithResep.menu
                    if (localMenu.id !in groupedByLocalMenu && existingMenuWithResep.resepList.isNotEmpty() && !isMenuPendingPush(localMenu.id)) {
                        val isSyncedUnchanged = lastSyncTime > 0L && localMenu.updatedAt in 1L..lastSyncTime
                        if (localMenu.id in masterMaps.updatedOrInsertedMenuIds || isSyncedUnchanged) {
                            menuDao.deleteResepMenuByMenuId(localMenu.id)
                        }
                    }
                }
            }
        }

        if (remoteResepAddOn.isNotEmpty() || (fetchStatus.resepAddOnSucceeded && lastSyncTime > 0L)) {
            val allLocalAddOnsWithResep = menuDao.getAllAddOnsWithResepOnce()
            val localAddOnWithResepById = allLocalAddOnsWithResep.associateBy { it.addOn.id }
            val localBahanIds = bahanBakuDao.getAllBahanOnce().map { it.id }.toSet()

            val groupedByLocalAddOn = linkedMapOf<Long, MutableMap<Long, Double>>()
            for (row in remoteResepAddOn) {
                if (row.jumlahPakai <= 0.0) continue
                val localAddOnId = masterMaps.remoteAddOnIdToLocalId[row.addOnId]
                    ?: row.addOnLocalId.takeIf { it > 0L && it in localAddOnWithResepById }
                    ?: row.addOnId.toLongOrNull()?.takeIf { it in localAddOnWithResepById }
                    ?: continue
                val localBahanId = masterMaps.remoteBahanIdToLocalId[row.bahanBakuId]
                    ?: row.bahanBakuLocalId.takeIf { it > 0L && it in localBahanIds }
                    ?: row.bahanBakuId.toLongOrNull()?.takeIf { it in localBahanIds }
                    ?: continue
                val ingredientMap = groupedByLocalAddOn.getOrPut(localAddOnId) { linkedMapOf() }
                ingredientMap[localBahanId] = row.jumlahPakai
            }

            for ((localAddOnId, ingredientMap) in groupedByLocalAddOn) {
                if (ingredientMap.isEmpty()) continue
                val existingAddOnWithResep = localAddOnWithResepById[localAddOnId] ?: continue
                val isLocalUnchangedSinceSync = lastSyncTime > 0L && existingAddOnWithResep.addOn.updatedAt in 1L..lastSyncTime
                val shouldApplyRemoteResep = localAddOnId in masterMaps.updatedOrInsertedAddOnIds ||
                    isLocalUnchangedSinceSync ||
                    existingAddOnWithResep.resepList.isEmpty() ||
                    lastSyncTime == 0L

                if (shouldApplyRemoteResep) {
                    menuDao.deleteResepAddOnByAddOnId(localAddOnId)
                    val entities = ingredientMap.entries.map { (bahanId, qty) ->
                        ResepAddOn(addOnId = localAddOnId, bahanId = bahanId, jumlahPakai = qty)
                    }
                    menuDao.insertResepAddOn(entities)
                }
            }

            if (fetchStatus.resepAddOnSucceeded) {
                for (existingAddOnWithResep in allLocalAddOnsWithResep) {
                    val localAddOn = existingAddOnWithResep.addOn
                    if (localAddOn.id !in groupedByLocalAddOn && existingAddOnWithResep.resepList.isNotEmpty()) {
                        val isSyncedUnchanged = lastSyncTime > 0L && localAddOn.updatedAt in 1L..lastSyncTime
                        if (localAddOn.id in masterMaps.updatedOrInsertedAddOnIds || isSyncedUnchanged) {
                            menuDao.deleteResepAddOnByAddOnId(localAddOn.id)
                        }
                    }
                }
            }
        }

        if (remoteMenuAddOnRefs.isNotEmpty() || masterMaps.updatedOrInsertedMenuIds.isNotEmpty() || (fetchStatus.menuAddOnRefsSucceeded && lastSyncTime > 0L)) {
            val allLocalMenusWithResep = menuDao.getAllMenusWithResepOnce()
            val localMenuWithResepById = allLocalMenusWithResep.associateBy { it.menu.id }
            val localAddOnIds = menuDao.getAllAddOnsOnce().map { it.id }.toSet()

            val groupedAddOnIdsByMenu = linkedMapOf<Long, MutableSet<Long>>()
            for (row in remoteMenuAddOnRefs) {
                val localMenuId = masterMaps.remoteMenuIdToLocalId[row.menuId]
                    ?: row.menuLocalId.takeIf { it > 0L && it in localMenuWithResepById }
                    ?: row.menuId.toLongOrNull()?.takeIf { it in localMenuWithResepById }
                    ?: continue
                val localAddOnId = masterMaps.remoteAddOnIdToLocalId[row.addOnId]
                    ?: row.addOnLocalId.takeIf { it > 0L && it in localAddOnIds }
                    ?: row.addOnId.toLongOrNull()?.takeIf { it in localAddOnIds }
                    ?: continue
                groupedAddOnIdsByMenu.getOrPut(localMenuId) { linkedSetOf() }.add(localAddOnId)
            }

            for ((localMenuId, addOnIdSet) in groupedAddOnIdsByMenu) {
                val existing = localMenuWithResepById[localMenuId] ?: continue
                val localMenu = existing.menu
                val isLocalUnchangedSinceSync = lastSyncTime > 0L && localMenu.updatedAt in 1L..lastSyncTime
                val shouldApply = localMenuId in masterMaps.updatedOrInsertedMenuIds ||
                    isLocalUnchangedSinceSync ||
                    existing.allowedAddOns.isEmpty()
                if (shouldApply) {
                    if (!localMenu.hasAddOn && addOnIdSet.isNotEmpty()) {
                        menuDao.updateMenu(localMenu.copy(hasAddOn = true))
                    }
                    menuDao.deleteMenuAddOnRefsByMenuId(localMenuId)
                    if (addOnIdSet.isNotEmpty()) {
                        menuDao.insertMenuAddOnRefs(
                            addOnIdSet.map { addOnId -> MenuAddOnCrossRef(menuId = localMenuId, addOnId = addOnId) }
                        )
                    }
                }
            }

            for (existing in allLocalMenusWithResep) {
                val localMenu = existing.menu
                if (localMenu.id !in groupedAddOnIdsByMenu && existing.allowedAddOns.isNotEmpty()) {
                    val isSyncedUnchanged = lastSyncTime > 0L && localMenu.updatedAt in 1L..lastSyncTime
                    val isUpdatedWithoutAddOn = localMenu.id in masterMaps.updatedOrInsertedMenuIds && !localMenu.hasAddOn
                    if (isUpdatedWithoutAddOn || (fetchStatus.menuAddOnRefsSucceeded && (isSyncedUnchanged || localMenu.id in masterMaps.updatedOrInsertedMenuIds))) {
                        menuDao.deleteMenuAddOnRefsByMenuId(localMenu.id)
                    }
                }
            }
        }
    }

    private suspend fun mergeRemoteWasteLogs(
        remoteWasteLogs: List<WasteLogSyncDto>,
        fetchSucceeded: Boolean,
        lastSyncTime: Long
    ) {
        if (fetchSucceeded && lastSyncTime > 0L) {
            val currentLocalWaste = bahanBakuDao.getAllLogWasteOnce()
            for (local in currentLocalWaste) {
                if (local.waktu in 1L..lastSyncTime) {
                    val stillInCloud = remoteWasteLogs.any { remote ->
                        val baseName = remote.namaItem.removeSuffix("(Produk Jadi)").trim()
                        val localBaseName = local.namaBahan.removeSuffix("(Produk Jadi)").trim()
                        val resolvedWaktu = remote.tanggal.takeIf { it > 0L } ?: 0L
                        val remoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }
                        (remoteCloudId.isNotBlank() && local.cloudId.equals(remoteCloudId, ignoreCase = true)) ||
                            (remote.cloudId.isBlank() && remote.localId > 0L && remote.localId == local.id && abs(local.waktu - resolvedWaktu) <= 2000L) ||
                            (abs(local.waktu - resolvedWaktu) <= 2000L &&
                                localBaseName.equals(baseName, ignoreCase = true) &&
                                abs(local.jumlahRusak - remote.jumlah) <= 1e-6 &&
                                local.nilaiKerugianHpp == remote.estimasiKerugian)
                    }
                    if (!stillInCloud) {
                        bahanBakuDao.deleteLogWaste(local)
                    }
                }
            }
        }

        if (remoteWasteLogs.isEmpty()) return
        val allBahanNow = bahanBakuDao.getAllBahanOnce()
        val allMenusNow = menuDao.getAllMenusOnce()
        val localWasteMutable = bahanBakuDao.getAllLogWasteOnce().toMutableList()

        remoteWasteLogs.forEach { remote ->
            val baseName = remote.namaItem.removeSuffix("(Produk Jadi)").trim()
            if (baseName.isBlank() || remote.jumlah <= 0.0) return@forEach
            val isProdukJadi = remote.tipeItem.contains("Produk", ignoreCase = true) ||
                remote.namaItem.contains("(Produk Jadi)", ignoreCase = true)
            val localNamaBahan = if (isProdukJadi) "$baseName (Produk Jadi)" else baseName
            val resolvedWaktu = remote.tanggal.takeIf { it > 0L } ?: System.currentTimeMillis()
            val remoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }

            val alreadyExists = localWasteMutable.any { local ->
                when {
                    remoteCloudId.isNotBlank() && local.cloudId.equals(remoteCloudId, ignoreCase = true) -> true
                    else -> {
                        val localBaseName = local.namaBahan.removeSuffix("(Produk Jadi)").trim()
                        abs(local.waktu - resolvedWaktu) <= 2000L &&
                            localBaseName.equals(baseName, ignoreCase = true) &&
                            abs(local.jumlahRusak - remote.jumlah) <= 1e-6 &&
                            local.nilaiKerugianHpp == remote.estimasiKerugian
                    }
                }
            }
            if (!alreadyExists) {
                val resolvedLocalItemId = if (isProdukJadi) {
                    allMenusNow.firstOrNull { it.nama.trim().equals(baseName, ignoreCase = true) }?.id
                        ?: remote.itemId.toLongOrNull()
                        ?: 0L
                } else {
                    allBahanNow.firstOrNull { it.nama.trim().equals(baseName, ignoreCase = true) }?.id
                        ?: remote.itemId.toLongOrNull()
                        ?: 0L
                }
                val newLog = LogWaste(
                    bahanId = resolvedLocalItemId,
                    namaBahan = localNamaBahan,
                    satuan = remote.satuan.ifBlank { if (isProdukJadi) "pcs" else "gram" },
                    jumlahRusak = remote.jumlah,
                    nilaiKerugianHpp = remote.estimasiKerugian,
                    alasan = remote.keterangan.ifBlank { "Rusak / Terbuang" },
                    waktu = resolvedWaktu,
                    cloudId = remoteCloudId.ifBlank { UUID.randomUUID().toString() }
                )
                val insertedId = bahanBakuDao.insertLogWaste(newLog)
                localWasteMutable.add(newLog.copy(id = insertedId))
            }
        }
    }

    private suspend fun mergeRemoteLogStok(
        remoteLogStok: List<LogStokSyncDto>,
        fetchSucceeded: Boolean,
        lastSyncTime: Long
    ) {
        if (fetchSucceeded && lastSyncTime > 0L) {
            val currentLocalLogs = bahanBakuDao.getAllLogStokOnce()
            for (local in currentLocalLogs) {
                if (local.waktu in 1L..lastSyncTime) {
                    val stillInCloud = remoteLogStok.any { remote ->
                        val cleanNama = remote.namaItem.trim()
                        val resolvedWaktu = remote.waktu.takeIf { it > 0L } ?: 0L
                        val remoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }
                        (remoteCloudId.isNotBlank() && local.cloudId.equals(remoteCloudId, ignoreCase = true)) ||
                            (remoteCloudId.isBlank() && remote.localId > 0L && local.id == remote.localId && abs(local.waktu - resolvedWaktu) <= 2000L) ||
                            (abs(local.waktu - resolvedWaktu) <= 2000L &&
                                local.namaItem.trim().equals(cleanNama, ignoreCase = true) &&
                                local.tipeAksi.equals(remote.resolvedTipeAksi(), ignoreCase = true) &&
                                abs(local.jumlahTambah - remote.resolvedJumlahTambah()) <= 1e-6)
                    }
                    if (!stillInCloud) {
                        bahanBakuDao.deleteLogStok(local)
                    }
                }
            }
        }

        if (remoteLogStok.isEmpty()) return
        val allBahanNow = bahanBakuDao.getAllBahanOnce()
        val allMenusNow = menuDao.getAllMenusOnce()
        val localLogStokMutable = bahanBakuDao.getAllLogStokOnce().toMutableList()

        remoteLogStok.forEach { remote ->
            val cleanNama = remote.namaItem.trim()
            if (cleanNama.isBlank()) return@forEach
            val resolvedWaktu = remote.waktu.takeIf { it > 0L } ?: System.currentTimeMillis()
            val remoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }
            val effectiveTipeAksi = remote.resolvedTipeAksi()
            val effectiveJumlah = remote.resolvedJumlahTambah()
            val effectiveBiaya = remote.resolvedTotalHargaBeli()

            val alreadyExists = localLogStokMutable.any { local ->
                when {
                    remoteCloudId.isNotBlank() && local.cloudId.equals(remoteCloudId, ignoreCase = true) -> true
                    remoteCloudId.isBlank() && remote.localId > 0L && local.id == remote.localId && abs(local.waktu - resolvedWaktu) <= 2000L -> true
                    else -> {
                        abs(local.waktu - resolvedWaktu) <= 2000L &&
                            local.namaItem.trim().equals(cleanNama, ignoreCase = true) &&
                            local.tipeAksi.equals(effectiveTipeAksi, ignoreCase = true) &&
                            abs(local.jumlahTambah - effectiveJumlah) <= 1e-6
                    }
                }
            }
            if (!alreadyExists) {
                val isProdukJadi = remote.kategoriItem.contains("Produk", ignoreCase = true) ||
                    (remote.menuLocalId ?: 0L) > 0L
                val resolvedItemId = if (isProdukJadi) {
                    allMenusNow.firstOrNull { it.nama.trim().equals(cleanNama, ignoreCase = true) }?.id
                        ?: remote.menuLocalId
                        ?: remote.itemId.toLongOrNull()
                        ?: 0L
                } else {
                    allBahanNow.firstOrNull { it.nama.trim().equals(cleanNama, ignoreCase = true) }?.id
                        ?: remote.bahanBakuLocalId
                        ?: remote.itemId.toLongOrNull()
                        ?: 0L
                }
                val newLog = LogStok(
                    itemId = resolvedItemId,
                    namaItem = cleanNama,
                    satuan = remote.satuan.ifBlank { if (isProdukJadi) "pcs" else "gram" },
                    tipeAksi = effectiveTipeAksi,
                    kategoriItem = remote.kategoriItem.ifBlank { if (isProdukJadi) "Produk Jadi" else "Bahan Baku" },
                    jumlahTambah = effectiveJumlah,
                    stokSebelum = remote.stokSebelum,
                    stokSesudah = remote.stokSesudah,
                    totalHargaBeli = effectiveBiaya,
                    qtyKemasan = remote.qtyKemasan?.takeIf { it > 0.0 },
                    isiPerKemasan = remote.isiPerKemasan?.takeIf { it > 0.0 },
                    catatan = remote.catatan.trim(),
                    waktu = resolvedWaktu,
                    cloudId = remoteCloudId.ifBlank { UUID.randomUUID().toString() }
                )
                val insertedId = bahanBakuDao.insertLogStok(newLog)
                localLogStokMutable.add(newLog.copy(id = insertedId))
            }
        }
    }

    private suspend fun mergeRemotePengeluaranKas(
        remotePengeluaranKas: List<PengeluaranKasSyncDto>,
        fetchSucceeded: Boolean,
        lastSyncTime: Long,
        tombstones: List<SyncDeleteTombstone>
    ) {
        val filteredRemote = remotePengeluaranKas.filterNot { remote ->
            SyncDeleteTombstoneStore.matchesPengeluaranKas(tombstones, remote)
        }

        if (fetchSucceeded && lastSyncTime > 0L) {
            val currentLocalKas = transaksiDao.getAllPengeluaranKasOnce()
            for (local in currentLocalKas) {
                if (local.waktu in 1L..lastSyncTime) {
                    val stillInCloud = filteredRemote.any { remote ->
                        val resolvedWaktu = if (remote.waktu > 0L) remote.waktu else remote.tanggal
                        val remoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }
                        (remoteCloudId.isNotBlank() && local.cloudId.equals(remoteCloudId, ignoreCase = true)) ||
                            (remoteCloudId.isBlank() && remote.localId > 0L && local.id == remote.localId && abs(local.waktu - resolvedWaktu) <= 2000L) ||
                            (abs(local.waktu - resolvedWaktu) <= 2000L &&
                                local.nominal == remote.nominal &&
                                local.keterangan.trim().equals(remote.keterangan.trim(), ignoreCase = true))
                    }
                    if (!stillInCloud) {
                        transaksiDao.deletePengeluaranKas(local)
                    }
                }
            }
        }

        if (filteredRemote.isEmpty()) return
        val localPengeluaranMutable = transaksiDao.getAllPengeluaranKasOnce().toMutableList()
        filteredRemote.forEach { remote ->
            val cleanKet = remote.keterangan.trim()
            if (cleanKet.isBlank() || remote.nominal <= 0L) return@forEach
            val resolvedWaktu = (if (remote.waktu > 0L) remote.waktu else remote.tanggal)
                .takeIf { it > 0L } ?: System.currentTimeMillis()
            val resolvedMetode = if (remote.metodePembayaran.equals("QRIS", ignoreCase = true)) "QRIS" else "Cash"
            val remoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }
            val alreadyExists = localPengeluaranMutable.any { local ->
                when {
                    remoteCloudId.isNotBlank() && local.cloudId.equals(remoteCloudId, ignoreCase = true) -> true
                    remoteCloudId.isBlank() && remote.localId > 0L && local.id == remote.localId && abs(local.waktu - resolvedWaktu) <= 2000L -> true
                    else -> {
                        abs(local.waktu - resolvedWaktu) <= 2000L &&
                            local.nominal == remote.nominal &&
                            local.keterangan.trim().equals(cleanKet, ignoreCase = true)
                    }
                }
            }
            if (!alreadyExists) {
                val newKas = PengeluaranKas(
                    waktu = resolvedWaktu,
                    keterangan = cleanKet,
                    nominal = remote.nominal,
                    metodePembayaran = resolvedMetode,
                    cloudId = remoteCloudId.ifBlank { UUID.randomUUID().toString() }
                )
                val insertedId = transaksiDao.insertPengeluaranKas(newKas)
                localPengeluaranMutable.add(newKas.copy(id = insertedId))
            }
        }
    }

    private suspend fun mergeRemoteShifts(
        remoteShifts: List<ShiftKasirSyncDto>,
        fetchSucceeded: Boolean,
        lastSyncTime: Long
    ) {
        if (fetchSucceeded && lastSyncTime > 0L) {
            val currentLocalShifts = shiftDao.getAllShiftsOnce()
            for (local in currentLocalShifts) {
                if (local.updatedAt in 1L..lastSyncTime && local.waktuBuka in 1L..lastSyncTime) {
                    val stillInCloud = remoteShifts.any { remote ->
                        val remoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }
                        val remoteDeviceId = remote.deviceId.trim()
                        (remoteCloudId.isNotBlank() && local.cloudId.equals(remoteCloudId, ignoreCase = true)) ||
                            (remoteDeviceId.isNotBlank() && local.deviceId == remoteDeviceId &&
                                remote.localId > 0L && local.id == remote.localId &&
                                abs(local.waktuBuka - remote.waktuBuka) <= 2000L) ||
                            (abs(local.waktuBuka - remote.waktuBuka) <= 2000L &&
                                local.namaKasir.trim().equals(remote.namaKasir.trim().ifBlank { "Pemilik" }, ignoreCase = true) &&
                                (remoteDeviceId.isBlank() || local.deviceId.isBlank() || local.deviceId == remoteDeviceId))
                    }
                    if (!stillInCloud) {
                        shiftDao.deleteShift(local)
                    }
                }
            }
        }

        if (remoteShifts.isEmpty()) return
        val localShiftsMutable = shiftDao.getAllShiftsOnce().toMutableList()
        remoteShifts
            .sortedBy { it.waktuBuka }
            .forEach { remote ->
                if (remote.waktuBuka <= 0L) return@forEach
                val cleanKasir = remote.namaKasir.trim().ifBlank { "Pemilik" }
                val resolvedStatus = if (remote.status.equals("TUTUP", ignoreCase = true)) "TUTUP" else "BUKA"
                val remoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }
                val remoteDeviceId = remote.deviceId.trim()
                val isSameDevice = remoteDeviceId.isBlank() || remoteDeviceId == deviceId

                val resolvedQris = remote.totalPenjualanQris.takeIf { it > 0L } ?: remote.totalPenjualanNonTunai
                val resolvedKasKecil = remote.totalKasKecilCash.takeIf { it > 0L } ?: remote.totalPengeluaranKas
                val resolvedSelisih = if (remote.selisih != 0L) remote.selisih else remote.selisihKas
                val resolvedCatatanTutup = remote.catatanTutup.ifBlank { remote.catatan }
                val resolvedUangDiharapkan = if (remote.uangDiharapkan > 0L || remote.modalAwal == 0L) {
                    remote.uangDiharapkan
                } else {
                    remote.modalAwal + remote.totalPenjualanTunai - resolvedKasKecil
                }

                val matchedIndex = localShiftsMutable.indexOfFirst { local ->
                    when {
                        remoteCloudId.isNotBlank() && local.cloudId.equals(remoteCloudId, ignoreCase = true) -> true
                        remoteDeviceId.isNotBlank() && local.deviceId == remoteDeviceId &&
                            remote.localId > 0L && local.id == remote.localId &&
                            abs(local.waktuBuka - remote.waktuBuka) <= 2000L -> true
                        remoteDeviceId.isBlank() && remote.localId > 0L && local.id == remote.localId &&
                            abs(local.waktuBuka - remote.waktuBuka) <= 2000L -> true
                        abs(local.waktuBuka - remote.waktuBuka) <= 2000L &&
                            local.namaKasir.trim().equals(cleanKasir, ignoreCase = true) &&
                            (remoteDeviceId.isBlank() || local.deviceId.isBlank() || local.deviceId == remoteDeviceId) -> true
                        else -> false
                    }
                }
                if (matchedIndex >= 0) {
                    val local = localShiftsMutable[matchedIndex]
                    val shouldUpdate = when {
                        local.status == "BUKA" && resolvedStatus == "TUTUP" -> true
                        local.status == "BUKA" && resolvedStatus == "BUKA" -> {
                            isSameDevice && (
                                remote.jumlahTransaksi > local.jumlahTransaksi ||
                                    (remote.updatedAt > local.updatedAt && remote.updatedAt > 0L)
                                )
                        }
                        else -> false
                    }
                    if (shouldUpdate) {
                        val updated = local.copy(
                            namaKasir = cleanKasir,
                            waktuTutup = remote.waktuTutup,
                            modalAwal = remote.modalAwal,
                            totalPenjualanTunai = remote.totalPenjualanTunai,
                            totalPenjualanQris = resolvedQris,
                            totalKasKecilCash = resolvedKasKecil,
                            uangDiharapkan = resolvedUangDiharapkan,
                            uangFisikAkhir = remote.uangFisikAkhir,
                            selisih = resolvedSelisih,
                            jumlahTransaksi = remote.jumlahTransaksi,
                            status = resolvedStatus,
                            catatanBuka = remote.catatanBuka,
                            catatanTutup = resolvedCatatanTutup,
                            cloudId = remoteCloudId.ifBlank { local.cloudId },
                            deviceId = remoteDeviceId.ifBlank { local.deviceId },
                            updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                        )
                        shiftDao.updateShift(updated)
                        localShiftsMutable[matchedIndex] = updated
                    }
                } else {
                    if (resolvedStatus == "BUKA" && !isSameDevice) return@forEach
                    val hasActiveShiftOnThisDevice = localShiftsMutable.any {
                        it.status == "BUKA" && (it.deviceId.isBlank() || it.deviceId == deviceId)
                    }
                    if (resolvedStatus == "BUKA" && hasActiveShiftOnThisDevice) return@forEach
                    val newShift = ShiftKasir(
                        namaKasir = cleanKasir,
                        waktuBuka = remote.waktuBuka,
                        waktuTutup = remote.waktuTutup,
                        modalAwal = remote.modalAwal,
                        totalPenjualanTunai = remote.totalPenjualanTunai,
                        totalPenjualanQris = resolvedQris,
                        totalKasKecilCash = resolvedKasKecil,
                        uangDiharapkan = resolvedUangDiharapkan,
                        uangFisikAkhir = remote.uangFisikAkhir,
                        selisih = resolvedSelisih,
                        jumlahTransaksi = remote.jumlahTransaksi,
                        status = resolvedStatus,
                        catatanBuka = remote.catatanBuka,
                        catatanTutup = resolvedCatatanTutup,
                        cloudId = remoteCloudId.ifBlank { UUID.randomUUID().toString() },
                        deviceId = remoteDeviceId,
                        updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                    val insertedId = shiftDao.insertShift(newShift)
                    localShiftsMutable.add(newShift.copy(id = insertedId))
                }
            }
    }

    suspend fun mergeHoldOrdersOnly(
        remoteHoldOrders: List<HoldOrderSyncDto>,
        pruneMissingSyncedHoldOrders: Boolean,
        tombstones: List<SyncDeleteTombstone>
    ) {
        val lastSyncTime = getPengaturanOnce().lastSyncTime
        mergeRemoteHoldOrders(
            remoteHoldOrders = remoteHoldOrders,
            pruneMissingSyncedHoldOrders = pruneMissingSyncedHoldOrders,
            lastSyncTime = lastSyncTime,
            tombstones = tombstones
        )
    }

    private suspend fun mergeRemoteHoldOrders(
        remoteHoldOrders: List<HoldOrderSyncDto>,
        pruneMissingSyncedHoldOrders: Boolean,
        lastSyncTime: Long,
        tombstones: List<SyncDeleteTombstone>
    ) {
        val filteredRemote = remoteHoldOrders.filterNot { remote ->
            SyncDeleteTombstoneStore.matchesHoldOrder(tombstones, remote)
        }

        val activeUserId = getPengaturanOnce().userId.trim()
        if (pruneMissingSyncedHoldOrders && lastSyncTime > 0L) {
            val currentLocalHolds = transaksiDao.getAllHoldOrdersOnce()
            for (local in currentLocalHolds) {
                val isPendingLocal = isCloudLinkedUserId(activeUserId) &&
                    PendingSyncStore.isPending(
                        userId = activeUserId,
                        table = PendingSyncStore.TABLE_HOLD_ORDERS,
                        localId = local.id,
                        cloudId = local.cloudId
                    )
                if (!isPendingLocal && local.waktuHold <= lastSyncTime && local.updatedAt <= lastSyncTime) {
                    val stillInCloud = filteredRemote.any { remote ->
                        val remoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }
                        val rWaktu = remote.resolvedWaktuHold()
                        val rLabel = remote.resolvedLabel()
                        when {
                            remoteCloudId.isNotBlank() && local.cloudId.equals(remoteCloudId, ignoreCase = true) -> true
                            remoteCloudId.isBlank() && remote.localId > 0L && remote.localId == local.id && abs(rWaktu - local.waktuHold) <= 2000L -> true
                            remoteCloudId.isBlank() -> abs(rWaktu - local.waktuHold) <= 2000L &&
                                rLabel.equals(local.namaPelangganAtauMeja.trim(), ignoreCase = true)
                            else -> false
                        }
                    }
                    if (!stillInCloud) {
                        transaksiDao.deleteHoldOrder(local)
                    }
                }
            }
        }

        if (filteredRemote.isEmpty()) return
        val localHoldsMutable = transaksiDao.getAllHoldOrdersOnce().toMutableList()
        val allMenusNow = menuDao.getAllMenusOnce()
        val menusById = allMenusNow.associateBy { it.id }
        val menusByName = allMenusNow.associateBy { it.nama.trim().lowercase() }
        val allAddOnsNow = menuDao.getAllAddOnsOnce()
        val addOnsById = allAddOnsNow.associateBy { it.id }
        val addOnsByName = allAddOnsNow.associateBy { it.nama.trim().lowercase() }

        filteredRemote.forEach { remote ->
            val cleanLabel = remote.resolvedLabel()
            if (cleanLabel.isBlank() || remote.itemsJson.isBlank()) return@forEach
            val resolvedWaktu = remote.resolvedWaktuHold().takeIf { it > 0L } ?: System.currentTimeMillis()
            val remoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }
            val resolvedOrderCode = remote.resolvedOrderCode.trim()
                .ifBlank { HoldOrderItemDraft.extractOrderCodeFromItemsJson(remote.itemsJson) }
                .ifBlank { HoldOrderItemDraft.extractWebOrderCode(remote.catatan) }
                .ifBlank { HoldOrderItemDraft.extractWebOrderCode(remoteCloudId) }
                .ifBlank { HoldOrderItemDraft.extractWebOrderCode(cleanLabel) }

            val matchedHold = localHoldsMutable.firstOrNull { local ->
                when {
                    remoteCloudId.isNotBlank() && local.cloudId.equals(remoteCloudId, ignoreCase = true) -> true
                    remoteCloudId.isBlank() && remote.localId > 0L && local.id == remote.localId && abs(local.waktuHold - resolvedWaktu) <= 2000L -> true
                    remoteCloudId.isBlank() -> abs(local.waktuHold - resolvedWaktu) <= 2000L &&
                        local.namaPelangganAtauMeja.trim().equals(cleanLabel, ignoreCase = true)
                    else -> false
                }
            }

            val drafts = HoldOrderItemDraft.fromJson(remote.itemsJson)
            val remappedItemsJson = if (drafts.isNotEmpty()) {
                val remappedDrafts = drafts.map { draft ->
                    val resolvedMenuId = menusById[draft.menuId]
                        ?.takeIf { it.nama.trim().equals(draft.namaMenu.trim(), ignoreCase = true) }
                        ?.id
                        ?: menusByName[draft.namaMenu.trim().lowercase()]?.id
                        ?: draft.menuId
                    val summaryNames = draft.addOnsSummary
                        .split(",")
                        .map { it.trim().lowercase() }
                        .filter { it.isNotEmpty() }
                    val resolvedAddOnIds = if (summaryNames.isNotEmpty()) {
                        val byName = summaryNames.mapNotNull { addOnsByName[it]?.id }
                        byName.ifEmpty { draft.addOnIds.filter { it in addOnsById } }
                    } else {
                        draft.addOnIds.filter { it in addOnsById }
                    }
                    draft.copy(
                        menuId = resolvedMenuId,
                        addOnIds = resolvedAddOnIds,
                        noOrder = resolvedOrderCode.ifBlank { draft.noOrder }
                    )
                }
                HoldOrderItemDraft.toJson(remappedDrafts)
            } else {
                HoldOrderItemDraft.attachOrderCodeToItemsJson(remote.itemsJson, resolvedOrderCode)
            }

            if (matchedHold != null) {
                val existingCode = HoldOrderItemDraft.extractOrderCodeFromItemsJson(matchedHold.itemsJson)
                val needsCodeBackfill = resolvedOrderCode.isNotBlank() && (
                    existingCode.isBlank() ||
                        (resolvedOrderCode.startsWith("QL-", ignoreCase = true) &&
                            !existingCode.equals(resolvedOrderCode, ignoreCase = true))
                    )
                if (remote.updatedAt > matchedHold.updatedAt) {
                    val updatedHold = matchedHold.copy(
                        namaPelangganAtauMeja = cleanLabel,
                        waktuHold = resolvedWaktu,
                        itemsJson = remappedItemsJson,
                        tipeDiskon = remote.tipeDiskon.ifBlank { "NOMINAL" },
                        nilaiDiskon = remote.nilaiDiskon,
                        totalEstimasi = remote.totalEstimasi,
                        tipePesanan = remote.tipePesanan.ifBlank { "Dine-In" },
                        nomorMeja = remote.nomorMeja,
                        cloudId = remoteCloudId.ifBlank { matchedHold.cloudId },
                        updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                    transaksiDao.updateHoldOrder(updatedHold)
                    val idx = localHoldsMutable.indexOfFirst { it.id == matchedHold.id }
                    if (idx >= 0) localHoldsMutable[idx] = updatedHold
                } else if (needsCodeBackfill) {
                    val updatedHold = matchedHold.copy(
                        itemsJson = HoldOrderItemDraft.attachOrderCodeToItemsJson(matchedHold.itemsJson, resolvedOrderCode)
                    )
                    transaksiDao.updateHoldOrder(updatedHold)
                    val idx = localHoldsMutable.indexOfFirst { it.id == matchedHold.id }
                    if (idx >= 0) localHoldsMutable[idx] = updatedHold
                }
            } else {
                val newHold = HoldOrder(
                    namaPelangganAtauMeja = cleanLabel,
                    waktuHold = resolvedWaktu,
                    itemsJson = remappedItemsJson,
                    tipeDiskon = remote.tipeDiskon.ifBlank { "NOMINAL" },
                    nilaiDiskon = remote.nilaiDiskon,
                    totalEstimasi = remote.totalEstimasi,
                    tipePesanan = remote.tipePesanan.ifBlank { "Dine-In" },
                    nomorMeja = remote.nomorMeja,
                    cloudId = remoteCloudId.ifBlank { UUID.randomUUID().toString() },
                    updatedAt = remote.updatedAt.takeIf { it > 0L } ?: resolvedWaktu
                )
                val insertedId = transaksiDao.insertHoldOrder(newHold)
                localHoldsMutable.add(newHold.copy(id = insertedId))
            }
        }
    }

    private suspend fun mergeRemoteTransaksi(
        remoteTransaksi: List<TransaksiSyncDto>,
        fetchSucceeded: Boolean,
        lastSyncTime: Long
    ) {
        if (fetchSucceeded && lastSyncTime > 0L) {
            val currentLocalTransaksi = transaksiDao.getAllTransaksiWithDetailsOnce().map { it.transaksi }
            for (local in currentLocalTransaksi) {
                if (local.isSynced && local.waktuTransaksi in 1L..lastSyncTime) {
                    val stillInCloud = remoteTransaksi.any { remote ->
                        val remoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }
                        val remoteStruk = remote.resolvedNomorStruk()
                        (remoteCloudId.isNotBlank() && local.cloudId.equals(remoteCloudId, ignoreCase = true)) ||
                            (remoteStruk.isNotBlank() && local.nomorStruk.equals(remoteStruk, ignoreCase = true))
                    }
                    if (!stillInCloud) {
                        transaksiDao.deleteTransaksiWithDetails(local)
                    }
                }
            }
        }

        if (remoteTransaksi.isEmpty()) return
        val allMenusByName = menuDao.getAllMenusOnce().associateBy { it.nama.trim().lowercase() }
        val localTransaksiNow = transaksiDao.getAllTransaksiWithDetailsOnce().map { it.transaksi }.toMutableList()

        remoteTransaksi.forEach { remote ->
            val remoteStruk = remote.resolvedNomorStruk()
            if (remoteStruk.isBlank() && remote.cloudId.isBlank() && remote.id.isBlank()) return@forEach
            val remoteCloudId = remote.cloudId.trim().ifBlank { remote.id.trim() }
            val existing = localTransaksiNow.firstOrNull { local ->
                when {
                    remoteCloudId.isNotBlank() && local.cloudId.equals(remoteCloudId, ignoreCase = true) -> true
                    remoteCloudId.isBlank() && remoteStruk.isNotBlank() ->
                        local.nomorStruk.equals(remoteStruk, ignoreCase = true)
                    else -> false
                }
            }
            if (existing == null) {
                val resolvedWaktu = if (remote.waktuTransaksi > 0L) remote.waktuTransaksi else remote.tanggal
                val resolvedMetode = remote.metodePembayaran.ifBlank { remote.metodeBayar }.ifBlank { "Tunai" }
                val newTransaksi = Transaksi(
                    nomorStruk = remoteStruk.ifBlank { "TRX-${resolvedWaktu}" },
                    waktuTransaksi = resolvedWaktu,
                    subtotal = remote.subtotal,
                    tipeDiskon = remote.tipeDiskon.ifBlank { "NOMINAL" },
                    nilaiDiskon = remote.nilaiDiskon,
                    diskonRupiah = remote.resolvedDiskonRupiah(),
                    totalBayar = remote.totalBayar,
                    totalHpp = remote.totalHpp,
                    metodePembayaran = resolvedMetode,
                    uangDiterima = remote.uangDiterima,
                    kembalian = remote.kembalian,
                    namaPelanggan = remote.namaPelanggan,
                    namaKasir = remote.namaKasir.ifBlank { "Pemilik" },
                    tipePesanan = remote.tipePesanan.ifBlank { "Dine-In" },
                    nomorMeja = remote.nomorMeja,
                    pajakPersen = remote.pajakPersen,
                    pajakRupiah = remote.pajakRupiah,
                    serviceChargePersen = remote.serviceChargePersen,
                    serviceChargeRupiah = remote.serviceChargeRupiah,
                    nominalTunai = remote.nominalTunai,
                    nominalQris = remote.nominalQris,
                    pembulatanRupiah = remote.pembulatanRupiah,
                    isVoid = remote.isVoid,
                    alasanVoid = remote.alasanVoid,
                    waktuVoid = remote.waktuVoid,
                    voidOleh = remote.voidOleh,
                    isSynced = true,
                    cloudId = remoteCloudId.ifBlank { UUID.randomUUID().toString() },
                    keteranganDiskon = remote.keteranganDiskon
                )
                val insertedId = transaksiDao.insertTransaksi(newTransaksi)
                val parsedDetails = parseDetailTransaksiFromItemsJson(
                    transaksiId = insertedId,
                    itemsJson = remote.itemsJson,
                    menusByName = allMenusByName
                )
                if (parsedDetails.isNotEmpty()) {
                    transaksiDao.insertDetails(parsedDetails)
                }
                localTransaksiNow.add(newTransaksi.copy(id = insertedId))
            } else {
                val shouldUpdateQueueCode = HoldOrderItemDraft.isOnlineQueueOrderCode(remoteStruk) &&
                    !existing.nomorStruk.equals(remoteStruk, ignoreCase = true)
                val needsVoidUpdate = remote.isVoid && !existing.isVoid
                if (needsVoidUpdate || shouldUpdateQueueCode) {
                    val updatedExisting = existing.copy(
                        nomorStruk = if (shouldUpdateQueueCode) remoteStruk else existing.nomorStruk,
                        isVoid = if (needsVoidUpdate) true else existing.isVoid,
                        alasanVoid = if (needsVoidUpdate) remote.alasanVoid.ifBlank { "Dibatalkan oleh Pemilik" } else existing.alasanVoid,
                        waktuVoid = if (needsVoidUpdate) remote.waktuVoid.takeIf { it > 0L } ?: System.currentTimeMillis() else existing.waktuVoid,
                        voidOleh = if (needsVoidUpdate) remote.voidOleh.ifBlank { "Pemilik" } else existing.voidOleh,
                        isSynced = true
                    )
                    transaksiDao.updateTransaksi(updatedExisting)
                }
            }
        }
    }

    private fun parseDetailTransaksiFromItemsJson(
        transaksiId: Long,
        itemsJson: String,
        menusByName: Map<String, Menu>
    ): List<DetailTransaksi> {
        if (itemsJson.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(itemsJson)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val namaMenu = obj.optString("nama").ifBlank { obj.optString("namaMenu") }.trim()
                    if (namaMenu.isBlank()) continue
                    val qty = obj.optInt("qty", 1).coerceAtLeast(1)
                    val harga = obj.optLong("harga", obj.optLong("hargaSatuanMenu", 0L))
                    val subtotal = obj.optLong("subtotal", obj.optLong("subtotalItem", harga * qty))
                    val addOn = obj.optString("addOn", obj.optString("addOnsSummary", ""))
                    val catatan = obj.optString("catatan", "")
                    val matchedMenu = menusByName[namaMenu.lowercase()]
                    add(
                        DetailTransaksi(
                            transaksiId = transaksiId,
                            menuId = matchedMenu?.id ?: 0L,
                            namaMenu = namaMenu,
                            qty = qty,
                            hargaSatuanMenu = harga,
                            addOnsSummary = addOn,
                            hargaTambahanAddOn = 0L,
                            catatan = catatan,
                            subtotalItem = subtotal,
                            hppPerUnit = 0L,
                            totalHppItem = 0L,
                            rincianPotongBahan = "[]"
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun importPulledCloudDataIfEmpty(
        remoteProfile: ProfileReadDto?,
        remoteMenus: List<MenuSyncDto>,
        remoteBahan: List<BahanBakuSyncDto>,
        remoteTransaksi: List<TransaksiSyncDto>,
        remoteKategori: List<KategoriSyncDto> = emptyList(),
        remoteResep: List<ResepMenuSyncDto> = emptyList(),
        remoteKaryawan: List<KaryawanSyncDto> = emptyList(),
        remoteWasteLogs: List<WasteLogSyncDto> = emptyList(),
        remotePengeluaranKas: List<PengeluaranKasSyncDto> = emptyList(),
        remoteAddOns: List<AddOnSyncDto> = emptyList(),
        remoteResepAddOn: List<ResepAddOnSyncDto> = emptyList(),
        remoteMenuAddOnRefs: List<MenuAddOnCrossRefSyncDto> = emptyList(),
        remoteShifts: List<ShiftKasirSyncDto> = emptyList(),
        remoteLogStok: List<LogStokSyncDto> = emptyList(),
        remoteHoldOrders: List<HoldOrderSyncDto> = emptyList()
    ) {
        importPulledCloudDataWithReport(
            remoteProfile = remoteProfile,
            remoteMenus = remoteMenus,
            remoteBahan = remoteBahan,
            remoteTransaksi = remoteTransaksi,
            remoteKategori = remoteKategori,
            remoteResep = remoteResep,
            remoteKaryawan = remoteKaryawan,
            remoteWasteLogs = remoteWasteLogs,
            remotePengeluaranKas = remotePengeluaranKas,
            remoteAddOns = remoteAddOns,
            remoteResepAddOn = remoteResepAddOn,
            remoteMenuAddOnRefs = remoteMenuAddOnRefs,
            remoteShifts = remoteShifts,
            remoteLogStok = remoteLogStok,
            remoteHoldOrders = remoteHoldOrders
        )
    }

    suspend fun importPulledCloudDataWithReport(
        remoteProfile: ProfileReadDto?,
        remoteMenus: List<MenuSyncDto>,
        remoteBahan: List<BahanBakuSyncDto>,
        remoteTransaksi: List<TransaksiSyncDto>,
        remoteKategori: List<KategoriSyncDto> = emptyList(),
        remoteResep: List<ResepMenuSyncDto> = emptyList(),
        remoteKaryawan: List<KaryawanSyncDto> = emptyList(),
        remoteWasteLogs: List<WasteLogSyncDto> = emptyList(),
        remotePengeluaranKas: List<PengeluaranKasSyncDto> = emptyList(),
        remoteAddOns: List<AddOnSyncDto> = emptyList(),
        remoteResepAddOn: List<ResepAddOnSyncDto> = emptyList(),
        remoteMenuAddOnRefs: List<MenuAddOnCrossRefSyncDto> = emptyList(),
        remoteShifts: List<ShiftKasirSyncDto> = emptyList(),
        remoteLogStok: List<LogStokSyncDto> = emptyList(),
        remoteHoldOrders: List<HoldOrderSyncDto> = emptyList(),
        fetchStatus: CloudFetchStatus = CloudFetchStatus()
    ): List<String> {
        val warnings = mutableListOf<String>()
        if (remoteProfile != null) {
            try {
                val current = getPengaturanOnce()
                val remoteUser = remoteProfile.username.trim().lowercase()
                val remoteStoreRaw = remoteProfile.namaToko.trim()
                val isLocalDefaultStore = current.namaToko.isBlank() || current.namaToko.trim().equals("Qilo", ignoreCase = true)
                val isRemoteDefaultStore = remoteStoreRaw.isBlank() || remoteStoreRaw.equals("Qilo", ignoreCase = true)
                val resolvedStoreName = when {
                    remoteStoreRaw.isNotBlank() && (!isRemoteDefaultStore || isLocalDefaultStore) -> remoteStoreRaw
                    else -> current.namaToko
                }

                val remoteOwnerRaw = remoteProfile.namaPemilik?.trim().orEmpty()
                val isLocalDefaultOwner = current.namaPemilik.trim().isBlank() ||
                    current.namaPemilik.trim().equals("Pemilik", ignoreCase = true)
                val isRemoteDefaultOwner = remoteOwnerRaw.isBlank() ||
                    remoteOwnerRaw.equals("Pemilik", ignoreCase = true)
                val resolvedNamaPemilik = when {
                    remoteOwnerRaw.isNotBlank() && (!isRemoteDefaultOwner || isLocalDefaultOwner) -> remoteOwnerRaw
                    else -> current.namaPemilik
                }
                val resolvedOwnerPin = remoteProfile.ownerPin
                    ?.trim()
                    ?.takeIf { it.length in 5..6 && it.all { ch -> ch.isDigit() } }
                    ?: current.ownerPin
                val resolvedRemoteNomorHp = (remoteProfile.nomorHp ?: remoteProfile.noTelepon)?.trim()
                val resolvedRemoteAlamat = remoteProfile.alamatDanTelepon.trim()
                    .ifBlank { remoteProfile.alamatToko?.trim().orEmpty() }
                val resolvedRemoteFooter = remoteProfile.footerStruk ?: remoteProfile.catatanStruk
                val resolvedQrisPayload = remoteProfile.qrisStaticPayload
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: current.qrisStaticPayload
                // Isolasi peran aktif: jangan timpa activeRole dan activeKaryawanNama dari cloud
                savePengaturan(
                    current.copy(
                        namaToko = resolvedStoreName,
                        alamatDanTelepon = resolvedRemoteAlamat.ifBlank { current.alamatDanTelepon },
                        nomorHp = resolvedRemoteNomorHp ?: current.nomorHp,
                        namaPemilik = resolvedNamaPemilik,
                        activeRole = current.activeRole,
                        activeKaryawanNama = current.activeKaryawanNama,
                        username = remoteUser.ifBlank { current.username },
                        headerTambahan = remoteProfile.headerTambahan ?: current.headerTambahan,
                        footerStruk = resolvedRemoteFooter ?: current.footerStruk,
                        tampilkanLogo = remoteProfile.tampilkanLogo ?: current.tampilkanLogo,
                        defaultPrinterName = remoteProfile.defaultPrinterName ?: current.defaultPrinterName,
                        defaultPrinterAddress = remoteProfile.defaultPrinterAddress ?: current.defaultPrinterAddress,
                        kitchenPrinterName = remoteProfile.kitchenPrinterName ?: current.kitchenPrinterName,
                        kitchenPrinterAddress = remoteProfile.kitchenPrinterAddress ?: current.kitchenPrinterAddress,
                        autoPrintStruk = remoteProfile.autoPrintStruk ?: current.autoPrintStruk,
                        jumlahSalinanStruk = (remoteProfile.jumlahSalinanStruk ?: current.jumlahSalinanStruk).coerceIn(1, 5),
                        autoPrintTiketDapur = remoteProfile.autoPrintTiketDapur ?: current.autoPrintTiketDapur,
                        defaultKasirGrid = remoteProfile.defaultKasirGrid ?: current.defaultKasirGrid,
                        notifStokMenipis = remoteProfile.notifStokMenipis ?: current.notifStokMenipis,
                        persenStokMenipis = (remoteProfile.persenStokMenipis ?: current.persenStokMenipis).coerceIn(1, 99),
                        themeMode = remoteProfile.themeMode?.takeIf { it.isNotBlank() } ?: current.themeMode,
                        accentTheme = remoteProfile.accentTheme?.takeIf { it.isNotBlank() } ?: current.accentTheme,
                        ownerPin = resolvedOwnerPin,
                        securityQuestion = remoteProfile.securityQuestion?.trim()?.ifBlank { current.securityQuestion } ?: current.securityQuestion,
                        securityAnswer = remoteProfile.securityAnswer?.trim()?.ifBlank { current.securityAnswer } ?: current.securityAnswer,
                        qrisStaticPayload = resolvedQrisPayload,
                        pajakPersen = (remoteProfile.pajakPersen ?: current.pajakPersen).coerceIn(0.0, 100.0),
                        serviceChargePersen = (remoteProfile.serviceChargePersen ?: current.serviceChargePersen).coerceIn(0.0, 100.0),
                        cashRoundingStep = com.example.util.CashRoundingHelper.normalizeStep(remoteProfile.cashRoundingStep ?: current.cashRoundingStep),
                        cashRoundingMode = com.example.util.CashRoundingMode.fromCode(remoteProfile.cashRoundingMode ?: current.cashRoundingMode).code,
                        shiftUseModalAwal = remoteProfile.shiftUseModalAwal ?: current.shiftUseModalAwal,
                        autoSyncEnabled = remoteProfile.autoSyncEnabled ?: current.autoSyncEnabled,
                        backupFolderUri = remoteProfile.backupFolderUri ?: current.backupFolderUri,
                        backupFolderLabel = remoteProfile.backupFolderLabel ?: current.backupFolderLabel,
                        lastBackupAt = maxOf(current.lastBackupAt, remoteProfile.lastBackupAt ?: 0L),
                        updatedAt = maxOf(current.updatedAt, remoteProfile.updatedAt)
                    )
                )
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                warnings.add("profiles: ${e.message ?: "gagal menyimpan profil"}")
            }
        }

        // Bersihkan item dummy bawaan bila cloud sudah memiliki data asli milik toko
        runCatching {
            if (remoteMenus.isNotEmpty()) {
                menuDao.getAllMenusOnce()
                    .filter { it.nama.startsWith("Dummy ", ignoreCase = true) }
                    .forEach { menuDao.deleteMenu(it) }
            }
            if (remoteBahan.isNotEmpty()) {
                bahanBakuDao.getAllBahanOnce()
                    .filter { it.nama.startsWith("Dummy ", ignoreCase = true) }
                    .forEach { bahanBakuDao.deleteBahan(it) }
            }
            if (remoteAddOns.isNotEmpty()) {
                menuDao.getAllAddOnsOnce()
                    .filter { it.nama.startsWith("Dummy ", ignoreCase = true) }
                    .forEach { menuDao.deleteAddOn(it) }
            }
        }

        warnings.addAll(
            mergePulledCloudUpdatesWithReport(
                remoteProfile = null,
                remoteMenus = remoteMenus,
                remoteBahan = remoteBahan,
                remoteKategori = remoteKategori,
                remoteResep = remoteResep,
                remoteKaryawan = remoteKaryawan,
                remoteWasteLogs = remoteWasteLogs,
                remotePengeluaranKas = remotePengeluaranKas,
                remoteAddOns = remoteAddOns,
                remoteResepAddOn = remoteResepAddOn,
                remoteMenuAddOnRefs = remoteMenuAddOnRefs,
                remoteShifts = remoteShifts,
                remoteLogStok = remoteLogStok,
                remoteHoldOrders = remoteHoldOrders,
                remoteTransaksi = remoteTransaksi,
                fetchStatus = fetchStatus,
                pruneMissingSyncedHoldOrders = false,
                forceMasterOverwrite = true
            )
        )
        if (remoteKategori.isNotEmpty() && fetchStatus.kategoriSucceeded) {
            runCatching {
                val remoteCatNames = remoteKategori
                    .map { it.nama.trim().lowercase() }
                    .filter { it.isNotBlank() }
                    .toSet()
                val usedMenuCats = menuDao.getAllMenusOnce()
                    .map { it.kategori.trim().lowercase() }
                    .toSet()
                kategoriDao.getAllKategoriOnce()
                    .filter { it.updatedAt == 0L }
                    .filter { cat ->
                        val key = cat.nama.trim().lowercase()
                        key !in remoteCatNames && key !in usedMenuCats
                    }
                    .forEach { kategoriDao.deleteKategori(it) }
            }
        }
        return warnings
    }

    // Reset Data
    suspend fun clearAllTransaksiData(): Result<Unit> {
        val currentPengaturan = getPengaturanOnce()
        val isCloudUser = currentPengaturan.userId.isNotBlank() &&
            !currentPengaturan.userId.startsWith("local-skip")
        val prePengeluaran = if (isCloudUser) transaksiDao.getAllPengeluaranKasOnce() else emptyList()
        val preHoldOrders = if (isCloudUser) transaksiDao.getAllHoldOrdersOnce() else emptyList()

        transaksiDao.clearAllTransaksiData()
        shiftDao.deleteAllShifts()

        if (!isCloudUser || !SupabaseManager.isConfigured()) {
            return Result.success(Unit)
        }

        val cloudResult = SupabaseManager.deleteAllUserTransaksiCloudData(currentPengaturan.userId)
        if (cloudResult.isFailure) {
            prePengeluaran.forEach { pengeluaran ->
                SyncDeleteTombstoneStore.addTombstone(
                    userId = currentPengaturan.userId,
                    tombstone = SyncDeleteTombstone(
                        table = "pengeluaran_kas",
                        cloudId = pengeluaran.cloudId,
                        localId = pengeluaran.id,
                        nameKey = pengeluaran.keterangan.trim(),
                        secondaryId = pengeluaran.nominal.toString(),
                        timestampKey = pengeluaran.waktu
                    )
                )
            }
            preHoldOrders.forEach { holdOrder ->
                SyncDeleteTombstoneStore.addTombstone(
                    userId = currentPengaturan.userId,
                    tombstone = SyncDeleteTombstone(
                        table = "hold_orders",
                        cloudId = holdOrder.cloudId,
                        localId = holdOrder.id,
                        nameKey = holdOrder.namaPelangganAtauMeja.trim(),
                        timestampKey = holdOrder.waktuHold
                    )
                )
            }
        }
        return cloudResult
    }

    suspend fun resetAllDatabase(): Result<Unit> {
        val currentPengaturan = getPengaturanOnce()
        val isCloudUser = currentPengaturan.userId.isNotBlank() &&
            !currentPengaturan.userId.startsWith("local-skip")
        val preKategori = if (isCloudUser) kategoriDao.getAllKategoriOnce() else emptyList()
        val preMenus = if (isCloudUser) menuDao.getAllMenusOnce() else emptyList()
        val preAddOns = if (isCloudUser) menuDao.getAllAddOnsOnce() else emptyList()
        val preBahan = if (isCloudUser) bahanBakuDao.getAllBahanOnce() else emptyList()
        val preKaryawan = if (isCloudUser) karyawanDao.getAllKaryawanOnce() else emptyList()
        val prePengeluaran = if (isCloudUser) transaksiDao.getAllPengeluaranKasOnce() else emptyList()
        val preHoldOrders = if (isCloudUser) transaksiDao.getAllHoldOrdersOnce() else emptyList()

        pendingMenuPushUpdatedAt.clear()
        if (isCloudUser) {
            PendingSyncStore.clearAllForUser(currentPengaturan.userId)
        }
        resetAllDatabaseAction()

        if (!isCloudUser || !SupabaseManager.isConfigured()) {
            return Result.success(Unit)
        }

        val resetProfile = getPengaturanOnce()
        val baseCategories = kategoriDao.getAllKategoriOnce()
        val cloudResult = SupabaseManager.resetAllUserCloudData(
            userId = currentPengaturan.userId,
            resetProfile = resetProfile,
            baseCategories = baseCategories
        )
        if (cloudResult.isSuccess) {
            updateLastSyncTime(System.currentTimeMillis())
        } else {
            preMenus.forEach { menu ->
                SyncDeleteTombstoneStore.addTombstone(
                    userId = currentPengaturan.userId,
                    tombstone = SyncDeleteTombstone(
                        table = "menus",
                        cloudId = menu.cloudId.trim(),
                        localId = menu.id,
                        nameKey = menu.nama.trim()
                    )
                )
            }
            preAddOns.forEach { addOn ->
                SyncDeleteTombstoneStore.addTombstone(
                    userId = currentPengaturan.userId,
                    tombstone = SyncDeleteTombstone(
                        table = "add_ons",
                        localId = addOn.id,
                        nameKey = addOn.nama.trim()
                    )
                )
            }
            preBahan.forEach { bahan ->
                SyncDeleteTombstoneStore.addTombstone(
                    userId = currentPengaturan.userId,
                    tombstone = SyncDeleteTombstone(
                        table = "bahan_baku",
                        localId = bahan.id,
                        nameKey = bahan.nama.trim()
                    )
                )
            }
            preKaryawan.forEach { karyawan ->
                SyncDeleteTombstoneStore.addTombstone(
                    userId = currentPengaturan.userId,
                    tombstone = SyncDeleteTombstone(
                        table = "karyawan",
                        localId = karyawan.id,
                        nameKey = karyawan.nama.trim()
                    )
                )
            }
            val baseCategoryNames = baseCategories.map { it.nama.trim().lowercase() }.toSet()
            preKategori
                .filter { it.nama.trim().lowercase() !in baseCategoryNames }
                .forEach { kat ->
                    SyncDeleteTombstoneStore.addTombstone(
                        userId = currentPengaturan.userId,
                        tombstone = SyncDeleteTombstone(
                            table = "kategori",
                            localId = kat.id,
                            nameKey = kat.nama.trim()
                        )
                    )
                }
            prePengeluaran.forEach { pengeluaran ->
                SyncDeleteTombstoneStore.addTombstone(
                    userId = currentPengaturan.userId,
                    tombstone = SyncDeleteTombstone(
                        table = "pengeluaran_kas",
                        cloudId = pengeluaran.cloudId,
                        localId = pengeluaran.id,
                        nameKey = pengeluaran.keterangan.trim(),
                        secondaryId = pengeluaran.nominal.toString(),
                        timestampKey = pengeluaran.waktu
                    )
                )
            }
            preHoldOrders.forEach { holdOrder ->
                SyncDeleteTombstoneStore.addTombstone(
                    userId = currentPengaturan.userId,
                    tombstone = SyncDeleteTombstone(
                        table = "hold_orders",
                        cloudId = holdOrder.cloudId,
                        localId = holdOrder.id,
                        nameKey = holdOrder.namaPelangganAtauMeja.trim(),
                        timestampKey = holdOrder.waktuHold
                    )
                )
            }
        }
        return cloudResult
    }
}
