package com.example

import com.example.data.local.dao.BahanBakuDao
import com.example.data.local.dao.KaryawanDao
import com.example.data.local.dao.KategoriDao
import com.example.data.local.dao.MenuDao
import com.example.data.local.dao.PengaturanDao
import com.example.data.local.dao.ResepBahanPair
import com.example.data.local.dao.ShiftDao
import com.example.data.local.dao.TransaksiDao
import com.example.data.local.entity.AddOn
import com.example.data.local.entity.AddOnWithResep
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.DetailTransaksi
import com.example.data.local.entity.HoldOrder
import com.example.data.local.entity.Karyawan
import com.example.data.local.entity.Kategori
import com.example.data.local.entity.LogStok
import com.example.data.local.entity.LogWaste
import com.example.data.local.entity.Menu
import com.example.data.local.entity.MenuAddOnCrossRef
import com.example.data.local.entity.MenuWithResep
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.ResepAddOn
import com.example.data.local.entity.ResepAddOnDetail
import com.example.data.local.entity.ResepMenu
import com.example.data.local.entity.ResepMenuDetail
import com.example.data.local.entity.ShiftKasir
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.remote.BahanBakuSyncDto
import com.example.data.remote.KategoriSyncDto
import com.example.data.remote.MenuSyncDto
import com.example.data.remote.PendingSyncStore
import com.example.data.remote.ProfileReadDto
import com.example.data.remote.SyncDeleteTombstone
import com.example.data.remote.SyncDeleteTombstoneStore
import com.example.data.repository.CloudFetchStatus
import com.example.data.repository.PosRepository
import com.example.ui.viewmodel.KasirViewModel
import com.example.ui.viewmodel.MenuViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccountSwitchIsolationTest {

    private class InMemoryBahanDao : BahanBakuDao {
        private var nextId = 1L
        private var nextWasteId = 1L
        private var nextLogId = 1L
        private val items = mutableListOf<BahanBaku>()
        private val wasteLogs = mutableListOf<LogWaste>()
        private val stockLogs = mutableListOf<LogStok>()
        private val itemsFlow = MutableStateFlow<List<BahanBaku>>(emptyList())
        private val wasteFlow = MutableStateFlow<List<LogWaste>>(emptyList())
        private val stockFlow = MutableStateFlow<List<LogStok>>(emptyList())

        override fun getAllBahan(): Flow<List<BahanBaku>> = itemsFlow
        override suspend fun getAllBahanOnce(): List<BahanBaku> = items.toList()
        override suspend fun getBahanById(id: Long): BahanBaku? = items.find { it.id == id }
        override suspend fun getBahanByNamaIgnoreCase(nama: String): BahanBaku? =
            items.find { it.nama.trim().equals(nama.trim(), ignoreCase = true) }

        override suspend fun insertBahan(bahan: BahanBaku): Long {
            val id = if (bahan.id > 0L) bahan.id else nextId++
            items.add(bahan.copy(id = id))
            itemsFlow.value = items.sortedBy { it.nama }
            return id
        }

        override suspend fun updateBahan(bahan: BahanBaku) {
            val idx = items.indexOfFirst { it.id == bahan.id }
            if (idx >= 0) {
                items[idx] = bahan
                itemsFlow.value = items.sortedBy { it.nama }
            }
        }

        override suspend fun updateStokAbsolute(bahanId: Long, stokBaru: Double, updatedAt: Long) {
            val idx = items.indexOfFirst { it.id == bahanId }
            if (idx >= 0) {
                items[idx] = items[idx].copy(stok = stokBaru, updatedAt = updatedAt)
                itemsFlow.value = items.sortedBy { it.nama }
            }
        }

        override suspend fun deleteBahan(bahan: BahanBaku) {
            items.removeAll { it.id == bahan.id }
            itemsFlow.value = items.sortedBy { it.nama }
        }

        override suspend fun deleteAllBahan() {
            items.clear()
            itemsFlow.value = emptyList()
        }

        override suspend fun insertLogWaste(logWaste: LogWaste): Long {
            val id = if (logWaste.id > 0L) logWaste.id else nextWasteId++
            wasteLogs.add(logWaste.copy(id = id))
            wasteFlow.value = wasteLogs.sortedByDescending { it.waktu }
            return id
        }

        override suspend fun deleteLogWaste(logWaste: LogWaste) {
            wasteLogs.removeAll { it.id == logWaste.id }
            wasteFlow.value = wasteLogs.sortedByDescending { it.waktu }
        }

        override fun getAllLogWaste(): Flow<List<LogWaste>> = wasteFlow
        override suspend fun getAllLogWasteOnce(): List<LogWaste> = wasteLogs.toList()
        override fun getLogWasteByPeriod(startTime: Long, endTime: Long): Flow<List<LogWaste>> =
            wasteFlow.map { list -> list.filter { it.waktu in startTime..endTime } }

        override suspend fun insertLogStok(logStok: LogStok): Long {
            val id = if (logStok.id > 0L) logStok.id else nextLogId++
            stockLogs.add(logStok.copy(id = id))
            stockFlow.value = stockLogs.sortedByDescending { it.waktu }
            return id
        }

        override suspend fun deleteLogStok(logStok: LogStok) {
            stockLogs.removeAll { it.id == logStok.id }
            stockFlow.value = stockLogs.sortedByDescending { it.waktu }
        }

        override fun getAllLogStok(): Flow<List<LogStok>> = stockFlow
        override suspend fun getAllLogStokOnce(): List<LogStok> = stockLogs.toList()
        override suspend fun getLogStokSinceOnce(sinceMillis: Long): List<LogStok> =
            stockLogs.filter { it.waktu >= sinceMillis }

        override fun getLogStokByPeriod(startTime: Long, endTime: Long): Flow<List<LogStok>> =
            stockFlow.map { list -> list.filter { it.waktu in startTime..endTime } }

        fun clearLogs() {
            wasteLogs.clear()
            stockLogs.clear()
            wasteFlow.value = emptyList()
            stockFlow.value = emptyList()
        }
    }

    private class InMemoryMenuDao(private val bahanDao: InMemoryBahanDao) : MenuDao {
        private var nextMenuId = 1L
        private var nextAddOnId = 1L
        private val menus = mutableListOf<Menu>()
        private val addOns = mutableListOf<AddOn>()
        private val resepMenu = mutableListOf<ResepMenu>()
        private val resepAddOn = mutableListOf<ResepAddOn>()
        private val crossRefs = mutableListOf<MenuAddOnCrossRef>()
        private val menusWithResepFlow = MutableStateFlow<List<MenuWithResep>>(emptyList())
        private val addOnsWithResepFlow = MutableStateFlow<List<AddOnWithResep>>(emptyList())

        private suspend fun refreshFlows() {
            val bahanById = bahanDao.getAllBahanOnce().associateBy { it.id }
            val addOnById = addOns.associateBy { it.id }
            menusWithResepFlow.value = menus
                .filter { it.isActive }
                .sortedWith(compareBy({ it.kategori }, { it.nama }))
                .map { m ->
                    MenuWithResep(
                        menu = m,
                        resepList = resepMenu.filter { it.menuId == m.id }.mapNotNull { rm ->
                            bahanById[rm.bahanId]?.let { ResepMenuDetail(rm, it) }
                        },
                        allowedAddOns = crossRefs.filter { it.menuId == m.id }.mapNotNull { ref ->
                            addOnById[ref.addOnId]
                        }
                    )
                }
            addOnsWithResepFlow.value = addOns
                .filter { it.isActive }
                .sortedBy { it.nama }
                .map { a ->
                    AddOnWithResep(
                        addOn = a,
                        resepList = resepAddOn.filter { it.addOnId == a.id }.mapNotNull { ra ->
                            bahanById[ra.bahanId]?.let { ResepAddOnDetail(ra, it) }
                        }
                    )
                }
        }

        override fun getAllMenuWithResep(): Flow<List<MenuWithResep>> = menusWithResepFlow
        override suspend fun getMenuWithResepById(menuId: Long): MenuWithResep? =
            menusWithResepFlow.value.find { it.menu.id == menuId }

        override suspend fun getAllMenusOnce(): List<Menu> = menus.toList()
        override suspend fun getAllMenusWithResepOnce(): List<MenuWithResep> = menusWithResepFlow.value
        override suspend fun getMenuByNamaIgnoreCase(nama: String): Menu? =
            menus.find { it.nama.trim().equals(nama.trim(), ignoreCase = true) }

        override suspend fun getMenuById(menuId: Long): Menu? = menus.find { it.id == menuId }
        override suspend fun getMenuByCloudId(cloudId: String): Menu? =
            menus.find { it.cloudId.isNotBlank() && it.cloudId.equals(cloudId, ignoreCase = true) }

        override suspend fun updateMenuCloudId(menuId: Long, cloudId: String) {
            val idx = menus.indexOfFirst { it.id == menuId }
            if (idx >= 0) {
                menus[idx] = menus[idx].copy(cloudId = cloudId)
                refreshFlows()
            }
        }

        override fun getAllAddOnWithResep(): Flow<List<AddOnWithResep>> = addOnsWithResepFlow
        override suspend fun getAddOnsWithResepByIds(ids: List<Long>): List<AddOnWithResep> =
            addOnsWithResepFlow.value.filter { it.addOn.id in ids }

        override suspend fun getAllAddOnsOnce(): List<AddOn> = addOns.toList()
        override suspend fun getAllAddOnsWithResepOnce(): List<AddOnWithResep> = addOnsWithResepFlow.value
        override suspend fun getAddOnById(addOnId: Long): AddOn? = addOns.find { it.id == addOnId }
        override suspend fun getAllResepMenuOnce(): List<ResepMenu> = resepMenu.toList()
        override suspend fun getAllResepAddOnOnce(): List<ResepAddOn> = resepAddOn.toList()
        override suspend fun getAllMenuAddOnCrossRefOnce(): List<MenuAddOnCrossRef> = crossRefs.toList()

        override suspend fun insertMenu(menu: Menu): Long {
            val id = if (menu.id > 0L) menu.id else nextMenuId++
            menus.add(menu.copy(id = id))
            refreshFlows()
            return id
        }

        override suspend fun updateMenu(menu: Menu) {
            val idx = menus.indexOfFirst { it.id == menu.id }
            if (idx >= 0) {
                menus[idx] = menu
                refreshFlows()
            }
        }

        override suspend fun deleteMenu(menu: Menu) {
            menus.removeAll { it.id == menu.id }
            refreshFlows()
        }

        override suspend fun updateStokDanHppDanMinimumProdukJadi(
            menuId: Long,
            stokBaru: Double,
            hppBaru: Long,
            stokMinimumBaru: Double,
            updatedAt: Long
        ) {
            val idx = menus.indexOfFirst { it.id == menuId }
            if (idx >= 0) {
                menus[idx] = menus[idx].copy(
                    stokLangsung = stokBaru,
                    hppLangsung = hppBaru,
                    stokMinimumLangsung = stokMinimumBaru,
                    updatedAt = updatedAt
                )
                refreshFlows()
            }
        }

        override suspend fun updateStokLangsung(menuId: Long, stokBaru: Double, updatedAt: Long) {
            val idx = menus.indexOfFirst { it.id == menuId }
            if (idx >= 0) {
                menus[idx] = menus[idx].copy(stokLangsung = stokBaru, updatedAt = updatedAt)
                refreshFlows()
            }
        }

        override suspend fun updateMenuAvailability(menuId: Long, isAvailable: Boolean, updatedAt: Long) {
            val idx = menus.indexOfFirst { it.id == menuId }
            if (idx >= 0) {
                menus[idx] = menus[idx].copy(isAvailable = isAvailable, updatedAt = updatedAt)
                refreshFlows()
            }
        }

        override suspend fun insertLogWaste(logWaste: LogWaste): Long = bahanDao.insertLogWaste(logWaste)
        override suspend fun insertLogStok(logStok: LogStok): Long = bahanDao.insertLogStok(logStok)

        override suspend fun insertResepMenu(resepList: List<ResepMenu>) {
            resepMenu.addAll(resepList)
            refreshFlows()
        }

        override suspend fun deleteResepMenuByMenuId(menuId: Long) {
            resepMenu.removeAll { it.menuId == menuId }
            refreshFlows()
        }

        override suspend fun deleteResepMenuItem(menuId: Long, bahanId: Long) {
            resepMenu.removeAll { it.menuId == menuId && it.bahanId == bahanId }
            refreshFlows()
        }

        override suspend fun insertMenuAddOnRefs(refs: List<MenuAddOnCrossRef>) {
            crossRefs.addAll(refs)
            refreshFlows()
        }

        override suspend fun deleteMenuAddOnRefsByMenuId(menuId: Long) {
            crossRefs.removeAll { it.menuId == menuId }
            refreshFlows()
        }

        override suspend fun deleteMenuAddOnRefsByAddOnId(addOnId: Long) {
            crossRefs.removeAll { it.addOnId == addOnId }
            refreshFlows()
        }

        override suspend fun deleteMenuAddOnRef(menuId: Long, addOnId: Long) {
            crossRefs.removeAll { it.menuId == menuId && it.addOnId == addOnId }
            refreshFlows()
        }

        override suspend fun insertAddOn(addOn: AddOn): Long {
            val id = if (addOn.id > 0L) addOn.id else nextAddOnId++
            addOns.add(addOn.copy(id = id))
            refreshFlows()
            return id
        }

        override suspend fun updateAddOn(addOn: AddOn) {
            val idx = addOns.indexOfFirst { it.id == addOn.id }
            if (idx >= 0) {
                addOns[idx] = addOn
                refreshFlows()
            }
        }

        override suspend fun deleteAddOn(addOn: AddOn) {
            addOns.removeAll { it.id == addOn.id }
            refreshFlows()
        }

        override suspend fun insertResepAddOn(resepList: List<ResepAddOn>) {
            resepAddOn.addAll(resepList)
            refreshFlows()
        }

        override suspend fun deleteResepAddOnByAddOnId(addOnId: Long) {
            resepAddOn.removeAll { it.addOnId == addOnId }
            refreshFlows()
        }

        override suspend fun deleteResepAddOnItem(addOnId: Long, bahanId: Long) {
            resepAddOn.removeAll { it.addOnId == addOnId && it.bahanId == bahanId }
            refreshFlows()
        }

        override suspend fun deleteAllMenuAddOnRefs() {
            crossRefs.clear()
            refreshFlows()
        }

        override suspend fun deleteAllResepMenu() {
            resepMenu.clear()
            refreshFlows()
        }

        override suspend fun deleteAllResepAddOn() {
            resepAddOn.clear()
            refreshFlows()
        }

        override suspend fun deleteAllMenus() {
            menus.clear()
            refreshFlows()
        }

        override suspend fun deleteAllAddOns() {
            addOns.clear()
            refreshFlows()
        }
    }

    private class InMemoryTransaksiDao(
        private val bahanDao: InMemoryBahanDao,
        private val menuDao: InMemoryMenuDao
    ) : TransaksiDao {
        private var nextTrxId = 1L
        private var nextHoldId = 1L
        private var nextKasId = 1L
        private val transaksiList = mutableListOf<Transaksi>()
        private val detailList = mutableListOf<DetailTransaksi>()
        private val holdOrders = mutableListOf<HoldOrder>()
        private val pengeluaranList = mutableListOf<PengeluaranKas>()
        private val trxFlow = MutableStateFlow<List<TransaksiWithDetails>>(emptyList())
        private val holdFlow = MutableStateFlow<List<HoldOrder>>(emptyList())
        private val kasFlow = MutableStateFlow<List<PengeluaranKas>>(emptyList())

        private fun refreshTrxFlow() {
            trxFlow.value = transaksiList
                .sortedByDescending { it.waktuTransaksi }
                .map { t -> TransaksiWithDetails(t, detailList.filter { it.transaksiId == t.id }) }
        }

        override fun getAllTransaksiWithDetails(): Flow<List<TransaksiWithDetails>> = trxFlow
        override suspend fun getAllTransaksiWithDetailsOnce(): List<TransaksiWithDetails> = trxFlow.value
        override suspend fun getUnsyncedTransaksiOnce(): List<Transaksi> =
            transaksiList.filter { !it.isSynced }

        override suspend fun getUnsyncedTransaksiWithDetailsOnce(): List<TransaksiWithDetails> =
            trxFlow.value.filter { !it.transaksi.isSynced }

        override suspend fun getTransaksiByNomorStruk(nomorStruk: String): Transaksi? =
            transaksiList.find { it.nomorStruk == nomorStruk }

        override suspend fun getTransaksiByCloudId(cloudId: String): Transaksi? =
            transaksiList.find { it.cloudId == cloudId }

        override suspend fun markTransaksiSynced(ids: List<Long>) {
            for (i in transaksiList.indices) {
                if (transaksiList[i].id in ids) {
                    transaksiList[i] = transaksiList[i].copy(isSynced = true)
                }
            }
            refreshTrxFlow()
        }

        override fun getTransaksiByPeriod(startTime: Long, endTime: Long): Flow<List<TransaksiWithDetails>> =
            trxFlow.map { list -> list.filter { it.transaksi.waktuTransaksi in startTime..endTime } }

        override suspend fun getTransaksiWithDetailsById(id: Long): TransaksiWithDetails? =
            trxFlow.value.find { it.transaksi.id == id }

        override suspend fun getTodayTransactionCount(dayStart: Long, dayEnd: Long): Int =
            transaksiList.count { it.waktuTransaksi in dayStart..dayEnd }

        override suspend fun insertTransaksi(transaksi: Transaksi): Long {
            val id = if (transaksi.id > 0L) transaksi.id else nextTrxId++
            transaksiList.add(transaksi.copy(id = id))
            refreshTrxFlow()
            return id
        }

        override suspend fun updateTransaksi(transaksi: Transaksi) {
            val idx = transaksiList.indexOfFirst { it.id == transaksi.id }
            if (idx >= 0) {
                transaksiList[idx] = transaksi
                refreshTrxFlow()
            }
        }

        override suspend fun deleteTransaksi(transaksi: Transaksi) {
            transaksiList.removeAll { it.id == transaksi.id }
            refreshTrxFlow()
        }

        override suspend fun deleteDetailsByTransaksiId(transaksiId: Long) {
            detailList.removeAll { it.transaksiId == transaksiId }
            refreshTrxFlow()
        }

        override suspend fun insertDetails(details: List<DetailTransaksi>) {
            detailList.addAll(details)
            refreshTrxFlow()
        }

        override fun getAllHoldOrders(): Flow<List<HoldOrder>> = holdFlow
        override suspend fun getAllHoldOrdersOnce(): List<HoldOrder> = holdOrders.toList()
        override suspend fun getHoldOrderById(id: Long): HoldOrder? = holdOrders.find { it.id == id }
        override suspend fun insertHoldOrder(holdOrder: HoldOrder): Long {
            val id = if (holdOrder.id > 0L) holdOrder.id else nextHoldId++
            holdOrders.add(holdOrder.copy(id = id))
            holdFlow.value = holdOrders.sortedByDescending { it.waktuHold }
            return id
        }

        override suspend fun updateHoldOrder(holdOrder: HoldOrder) {
            val idx = holdOrders.indexOfFirst { it.id == holdOrder.id }
            if (idx >= 0) {
                holdOrders[idx] = holdOrder
                holdFlow.value = holdOrders.sortedByDescending { it.waktuHold }
            }
        }

        override suspend fun deleteHoldOrder(holdOrder: HoldOrder) {
            holdOrders.removeAll { it.id == holdOrder.id }
            holdFlow.value = holdOrders.sortedByDescending { it.waktuHold }
        }

        override suspend fun deleteHoldOrderById(id: Long) {
            holdOrders.removeAll { it.id == id }
            holdFlow.value = holdOrders.sortedByDescending { it.waktuHold }
        }

        override fun getAllPengeluaranKas(): Flow<List<PengeluaranKas>> = kasFlow
        override suspend fun getAllPengeluaranKasOnce(): List<PengeluaranKas> = pengeluaranList.toList()
        override fun getPengeluaranKasByPeriod(startTime: Long, endTime: Long): Flow<List<PengeluaranKas>> =
            kasFlow.map { list -> list.filter { it.waktu in startTime..endTime } }

        override suspend fun insertPengeluaranKas(pengeluaran: PengeluaranKas): Long {
            val id = if (pengeluaran.id > 0L) pengeluaran.id else nextKasId++
            pengeluaranList.add(pengeluaran.copy(id = id))
            kasFlow.value = pengeluaranList.sortedByDescending { it.waktu }
            return id
        }

        override suspend fun deletePengeluaranKas(pengeluaran: PengeluaranKas) {
            pengeluaranList.removeAll { it.id == pengeluaran.id }
            kasFlow.value = pengeluaranList.sortedByDescending { it.waktu }
        }

        override suspend fun findMenuById(menuId: Long): Menu? = menuDao.getMenuById(menuId)
        override suspend fun updateStokMenuLangsung(menuId: Long, stokBaru: Double, updatedAt: Long) =
            menuDao.updateStokLangsung(menuId, stokBaru, updatedAt)

        override suspend fun findBahanById(bahanId: Long): BahanBaku? = bahanDao.getBahanById(bahanId)
        override suspend fun updateStokBahan(bahanId: Long, stokBaru: Double, updatedAt: Long) =
            bahanDao.updateStokAbsolute(bahanId, stokBaru, updatedAt)

        override suspend fun getResepMenuRaw(menuId: Long): List<ResepBahanPair> =
            menuDao.getAllResepMenuOnce().filter { it.menuId == menuId }.map { ResepBahanPair(it.bahanId, it.jumlahPakai) }

        override suspend fun getResepAddOnRaw(addOnId: Long): List<ResepBahanPair> =
            menuDao.getAllResepAddOnOnce().filter { it.addOnId == addOnId }.map { ResepBahanPair(it.bahanId, it.jumlahPakai) }

        override suspend fun getTransaksiSinceOnce(sinceMillis: Long): List<TransaksiWithDetails> =
            trxFlow.value.filter { it.transaksi.waktuTransaksi >= sinceMillis }

        override suspend fun getPengeluaranSinceOnce(sinceMillis: Long): List<PengeluaranKas> =
            pengeluaranList.filter { it.waktu >= sinceMillis }

        override suspend fun markTransaksiVoid(id: Long, alasan: String, waktu: Long, voidOleh: String) {}
        override suspend fun findActiveShiftForTx(deviceId: String): ShiftKasir? = null
        override suspend fun updateShiftTotalsInTx(
            shiftId: Long,
            penjualanTunai: Long,
            penjualanQris: Long,
            kasKecilCash: Long,
            uangDiharapkan: Long,
            jumlahTransaksi: Int,
            resolvedDeviceId: String,
            updatedAt: Long
        ) {}

        override suspend fun deleteAllDetailTransaksi() {
            detailList.clear()
            refreshTrxFlow()
        }

        override suspend fun deleteAllTransaksi() {
            transaksiList.clear()
            refreshTrxFlow()
        }

        override suspend fun deleteAllHoldOrders() {
            holdOrders.clear()
            holdFlow.value = emptyList()
        }

        override suspend fun deleteAllPengeluaranKas() {
            pengeluaranList.clear()
            kasFlow.value = emptyList()
        }

        override suspend fun deleteAllLogWaste() {
            bahanDao.clearLogs()
        }

        override suspend fun deleteAllLogStok() {
            bahanDao.clearLogs()
        }
    }

    private class InMemoryKategoriDao(private val menuDao: InMemoryMenuDao) : KategoriDao {
        private var nextId = 1L
        private val list = mutableListOf<Kategori>()
        private val flow = MutableStateFlow<List<Kategori>>(emptyList())

        private fun refresh() {
            flow.value = list.sortedWith(compareBy({ it.urutan }, { it.id }))
        }

        override fun getAllKategori(): Flow<List<Kategori>> = flow
        override suspend fun getAllKategoriOnce(): List<Kategori> = flow.value
        override suspend fun getMaxUrutan(): Int? = list.maxOfOrNull { it.urutan }
        override suspend fun countMenusByKategori(namaKategori: String): Int =
            menuDao.getAllMenusOnce().count { it.kategori.equals(namaKategori, ignoreCase = true) }

        override suspend fun insertKategori(kategori: Kategori): Long {
            val id = if (kategori.id > 0L) kategori.id else nextId++
            list.add(kategori.copy(id = id))
            refresh()
            return id
        }

        override suspend fun updateKategori(kategori: Kategori) {
            val idx = list.indexOfFirst { it.id == kategori.id }
            if (idx >= 0) {
                list[idx] = kategori
                refresh()
            }
        }

        override suspend fun deleteKategori(kategori: Kategori) {
            list.removeAll { it.id == kategori.id }
            refresh()
        }

        override suspend fun deleteAllKategori() {
            list.clear()
            refresh()
        }

        override suspend fun renameMenuKategori(oldName: String, newName: String, updatedAt: Long) {}
    }

    private class InMemoryPengaturanDao : PengaturanDao {
        private val state = MutableStateFlow<PengaturanToko?>(PengaturanToko())
        override fun observePengaturan(): Flow<PengaturanToko?> = state
        override suspend fun getPengaturanOnce(): PengaturanToko? = state.value
        override suspend fun upsertPengaturan(pengaturan: PengaturanToko) {
            state.value = pengaturan
        }
    }

    private class InMemoryKaryawanDao : KaryawanDao {
        private var nextId = 1L
        private val list = mutableListOf<Karyawan>()
        private val flow = MutableStateFlow<List<Karyawan>>(emptyList())
        override fun getAllKaryawan(): Flow<List<Karyawan>> = flow
        override suspend fun getAllKaryawanOnce(): List<Karyawan> = list.toList()
        override fun getActiveKaryawan(): Flow<List<Karyawan>> = flow.map { it.filter { k -> k.isActive } }
        override suspend fun getKaryawanById(id: Long): Karyawan? = list.find { it.id == id }
        override suspend fun getKaryawanByNama(nama: String): Karyawan? =
            list.find { it.nama.equals(nama, ignoreCase = true) }

        override suspend fun insertKaryawan(karyawan: Karyawan): Long {
            val id = if (karyawan.id > 0L) karyawan.id else nextId++
            list.add(karyawan.copy(id = id))
            flow.value = list.sortedBy { it.nama }
            return id
        }

        override suspend fun updateKaryawan(karyawan: Karyawan) {
            val idx = list.indexOfFirst { it.id == karyawan.id }
            if (idx >= 0) {
                list[idx] = karyawan
                flow.value = list.sortedBy { it.nama }
            }
        }

        override suspend fun deleteKaryawan(karyawan: Karyawan) {
            list.removeAll { it.id == karyawan.id }
            flow.value = list.sortedBy { it.nama }
        }

        override suspend fun deleteAllKaryawan() {
            list.clear()
            flow.value = emptyList()
        }
    }

    private class InMemoryShiftDao : ShiftDao {
        private var nextId = 1L
        private val list = mutableListOf<ShiftKasir>()
        private val flow = MutableStateFlow<List<ShiftKasir>>(emptyList())

        override fun observeActiveShift(deviceId: String): Flow<ShiftKasir?> =
            flow.map { it.firstOrNull { s -> s.status == "BUKA" } }

        override suspend fun getActiveShiftOnce(deviceId: String): ShiftKasir? =
            list.firstOrNull { it.status == "BUKA" }

        override fun observeActiveShift(): Flow<ShiftKasir?> =
            flow.map { it.firstOrNull { s -> s.status == "BUKA" } }

        override suspend fun getActiveShiftOnce(): ShiftKasir? =
            list.firstOrNull { it.status == "BUKA" }

        override fun getAllShifts(): Flow<List<ShiftKasir>> = flow
        override suspend fun getAllShiftsOnce(): List<ShiftKasir> = list.toList()
        override fun getRecentClosedShifts(limit: Int): Flow<List<ShiftKasir>> =
            flow.map { it.filter { s -> s.status == "TUTUP" }.take(limit) }

        override suspend fun insertShift(shift: ShiftKasir): Long {
            val id = if (shift.id > 0L) shift.id else nextId++
            list.add(shift.copy(id = id))
            flow.value = list.toList()
            return id
        }

        override suspend fun updateShift(shift: ShiftKasir) {
            val idx = list.indexOfFirst { it.id == shift.id }
            if (idx >= 0) {
                list[idx] = shift
                flow.value = list.toList()
            }
        }

        override suspend fun deleteShift(shift: ShiftKasir) {
            list.removeAll { it.id == shift.id }
            flow.value = list.toList()
        }

        override suspend fun deleteAllShifts() {
            list.clear()
            flow.value = emptyList()
        }
    }

    private val mainDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
        PendingSyncStore.clearAllForTest()
        SyncDeleteTombstoneStore.clearAllForTest()
    }

    @After
    fun tearDown() {
        PendingSyncStore.clearAllForTest()
        SyncDeleteTombstoneStore.clearAllForTest()
        Dispatchers.resetMain()
    }

    private fun createRepository(): Triple<PosRepository, InMemoryMenuDao, InMemoryTransaksiDao> {
        val bahanDao = InMemoryBahanDao()
        val menuDao = InMemoryMenuDao(bahanDao)
        val transaksiDao = InMemoryTransaksiDao(bahanDao, menuDao)
        val kategoriDao = InMemoryKategoriDao(menuDao)
        val pengaturanDao = InMemoryPengaturanDao()
        val karyawanDao = InMemoryKaryawanDao()
        val shiftDao = InMemoryShiftDao()

        val repository = PosRepository(
            bahanBakuDao = bahanDao,
            menuDao = menuDao,
            transaksiDao = transaksiDao,
            kategoriDao = kategoriDao,
            pengaturanDao = pengaturanDao,
            karyawanDao = karyawanDao,
            shiftDao = shiftDao,
            deviceId = "test-device-account-switch",
            connectivityCheck = { false }
        )
        return Triple(repository, menuDao, transaksiDao)
    }

    @Test
    fun `logout clears Account A data so logging into Account B downloads and shows only Account B menus and settings`() = runTest {
        val (repo, menuDao, transaksiDao) = createRepository()
        val nowA = 1_800_000_000_000L

        // 1. Account A logs in and populates menus, bahan, kategori, transaksi, karyawan, & profile
        repo.saveAuthSession(
            userId = "user-a",
            email = "akuna@qilo.id",
            username = "akuna",
            namaToko = "Kedai Akun A"
        )
        repo.savePengaturan(
            repo.getPengaturanOnce().copy(
                namaPemilik = "Owner A",
                ownerPin = "111222",
                qrisStaticPayload = "QRIS-AKUN-A",
                defaultPrinterName = "Printer Kasir 58mm",
                themeMode = "DARK",
                lastSyncTime = nowA,
                updatedAt = nowA
            )
        )
        val bahanA = repo.tambahAtauRestockBahan("Biji Kopi Akun A", "gram", 1000.0, 200_000.0)
        repo.addKategori("Kategori Khusus A")
        repo.saveMenuWithResep(
            menuId = null,
            nama = "Kopi Susu Akun A",
            kategori = "Kategori Khusus A",
            hargaJual = 22000L,
            komposisi = listOf(bahanA.id to 18.0)
        )
        repo.insertKaryawan(Karyawan(nama = "Kasir A", pin = "123456", isActive = true))
        transaksiDao.insertTransaksi(
            Transaksi(
                nomorStruk = "KK-A-001",
                waktuTransaksi = nowA,
                subtotal = 22000L,
                tipeDiskon = "NOMINAL",
                nilaiDiskon = 0L,
                diskonRupiah = 0L,
                totalBayar = 22000L,
                totalHpp = 4000L,
                metodePembayaran = "Tunai",
                uangDiterima = 25000L,
                kembalian = 3000L,
                isSynced = true,
                cloudId = "trx-a-1"
            )
        )
        SyncDeleteTombstoneStore.addTombstone(
            userId = "user-a",
            tombstone = SyncDeleteTombstone(table = "menus", localId = 99L, nameKey = "Menu Terhapus A")
        )

        assertTrue(repo.getAllMenusOnce().any { it.nama == "Kopi Susu Akun A" })
        assertEquals(1, repo.getAllTransaksiWithDetailsOnce().size)

        // 2. Logout from Account A
        repo.logoutCloudAccount()

        val afterLogout = repo.getPengaturanOnce()
        assertEquals("", afterLogout.userId)
        assertEquals("", afterLogout.userEmail)
        assertEquals(0L, afterLogout.lastSyncTime)
        assertEquals(0L, afterLogout.updatedAt)
        assertEquals("Qilo", afterLogout.namaToko)
        assertEquals("Pemilik", afterLogout.namaPemilik)
        assertEquals("", afterLogout.ownerPin)
        assertEquals("", afterLogout.qrisStaticPayload)
        // Device-local hardware/theme preferences are preserved
        assertEquals("Printer Kasir 58mm", afterLogout.defaultPrinterName)
        assertEquals("DARK", afterLogout.themeMode)

        // All Account A business data is gone
        assertTrue(repo.getAllMenusOnce().isEmpty())
        assertTrue(repo.getAllBahanOnce().isEmpty())
        assertTrue(repo.getAllTransaksiWithDetailsOnce().isEmpty())
        assertTrue(repo.getAllKaryawanOnce().isEmpty())
        assertTrue(repo.getAllShiftsOnce().isEmpty())
        assertTrue(SyncDeleteTombstoneStore.getTombstones("user-a").isEmpty())
        assertFalse(PendingSyncStore.hasAnyPending("user-a"))

        // 3. Account B logs in: DB is effectively empty -> fresh cloud pull imports ONLY Account B
        val nowB = 1_800_100_000_000L
        assertTrue(repo.getAllMenusOnce().isEmpty() && repo.getAllTransaksiWithDetailsOnce().isEmpty())

        val warnings = repo.importPulledCloudDataWithReport(
            remoteProfile = ProfileReadDto(
                id = "user-b",
                email = "akunb@qilo.id",
                username = "akunb",
                namaToko = "Kedai Akun B",
                namaPemilik = "Owner B",
                ownerPin = "654321",
                qrisStaticPayload = "QRIS-AKUN-B",
                updatedAt = nowB
            ),
            remoteKategori = listOf(
                KategoriSyncDto(id = "kat-b-1", userId = "user-b", nama = "Signature B", urutan = 0, updatedAt = nowB)
            ),
            remoteBahan = listOf(
                BahanBakuSyncDto(
                    id = "bahan-b-1",
                    userId = "user-b",
                    nama = "Bubuk Matcha Akun B",
                    satuan = "gram",
                    stok = 500.0,
                    hargaModalPerSatuan = 300.0,
                    updatedAt = nowB
                )
            ),
            remoteMenus = listOf(
                MenuSyncDto(
                    id = "menu-b-1",
                    cloudId = "menu-b-1",
                    userId = "user-b",
                    nama = "Matcha Latte Akun B",
                    kategori = "Signature B",
                    hargaJual = 28000L,
                    isActive = true,
                    updatedAt = nowB
                )
            ),
            remoteTransaksi = emptyList(),
            fetchStatus = CloudFetchStatus(
                profileSucceeded = true,
                kategoriSucceeded = true,
                bahanSucceeded = true,
                menusSucceeded = true,
                transaksiSucceeded = true
            )
        )
        repo.saveAuthSession(userId = "user-b", email = "akunb@qilo.id", username = "akunb")

        assertTrue(warnings.isEmpty())
        val menusAfterB = menuDao.getAllMenusOnce().map { it.nama }
        assertEquals(listOf("Matcha Latte Akun B"), menusAfterB)
        assertFalse("Account A menu must never appear for Account B", menusAfterB.contains("Kopi Susu Akun A"))

        val bahanAfterB = repo.getAllBahanOnce().map { it.nama }
        assertEquals(listOf("Bubuk Matcha Akun B"), bahanAfterB)

        val kategoriAfterB = repo.getAllKategoriOnce().map { it.nama }
        assertEquals(listOf("Signature B"), kategoriAfterB)

        val settingsB = repo.getPengaturanOnce()
        assertEquals("user-b", settingsB.userId)
        assertEquals("Kedai Akun B", settingsB.namaToko)
        assertEquals("Owner B", settingsB.namaPemilik)
        assertEquals("654321", settingsB.ownerPin)
        assertEquals("QRIS-AKUN-B", settingsB.qrisStaticPayload)
    }

    @Test
    fun `KasirViewModel and MenuViewModel reset in-memory drafts when userId changes or logs out`() = runTest {
        val (repo, menuDao, _) = createRepository()
        repo.saveAuthSession(userId = "user-a", email = "a@qilo.id", namaToko = "Toko A")
        val menuId = menuDao.insertMenu(
            Menu(
                cloudId = "m-a-1",
                nama = "Menu A",
                kategori = "Kopi",
                hargaJual = 15000L,
                isActive = true,
                isProdukJadi = true,
                stokLangsung = 10.0,
                updatedAt = 1000L
            )
        )

        val kasirVm = KasirViewModel(repo)
        val menuVm = MenuViewModel(repo)

        val kasirJob = backgroundScope.launch { kasirVm.uiState.collect {} }
        val menuJob = backgroundScope.launch { menuVm.uiState.collect {} }
        advanceUntilIdle()

        val menuWithResep = menuDao.getMenuWithResepById(menuId)!!
        kasirVm.addItemToCart(menuWithResep, emptyList(), "")
        menuVm.onNamaChange("Draft Menu Akun A")
        advanceUntilIdle()

        assertEquals(1, kasirVm.uiState.value.cartItems.size)
        assertEquals("Draft Menu Akun A", menuVm.uiState.value.namaInput)

        // Logout clears userId -> ViewModel drafts must reset immediately
        repo.logoutCloudAccount()
        advanceUntilIdle()

        assertTrue(kasirVm.uiState.value.cartItems.isEmpty())
        assertEquals("", menuVm.uiState.value.namaInput)

        kasirJob.cancel()
        menuJob.cancel()
    }
}
