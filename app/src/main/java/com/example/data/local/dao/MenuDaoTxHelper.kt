package com.example.data.local.dao

import com.example.data.local.entity.AddOn
import com.example.data.local.entity.LogStok
import com.example.data.local.entity.LogWaste
import com.example.data.local.entity.Menu
import com.example.data.local.entity.MenuAddOnCrossRef
import com.example.data.local.entity.ResepAddOn
import com.example.data.local.entity.ResepMenu
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToLong

internal data class SaveMenuParams(
    val menuId: Long?,
    val nama: String,
    val kategori: String,
    val hargaJual: Long,
    val komposisi: List<Pair<Long, Double>>,
    val hasAddOn: Boolean,
    val allowedAddOnIds: List<Long>,
    val isProdukJadi: Boolean,
    val stokLangsung: Double,
    val stokMinimumLangsung: Double,
    val hppLangsung: Long
) {
    val cleanNama: String = nama.trim()
    val cleanStok: Double = if (isProdukJadi) stokLangsung else 0.0
    val cleanMinStok: Double = if (isProdukJadi) stokMinimumLangsung.coerceAtLeast(0.0) else 5.0
    val cleanHpp: Long = if (isProdukJadi) hppLangsung.coerceAtLeast(0L) else 0L
}

private data class RestockProdukPlan(
    val menuId: Long,
    val totalStokBaru: Double,
    val hppRataRataBaru: Long,
    val finalStokMinimum: Double,
    val now: Long,
    val logStok: LogStok,
    val updatedMenu: Menu
)

private data class WasteProdukPlan(
    val stokBaru: Double,
    val logWaste: LogWaste
)

private data class OpnameProdukPlan(
    val stokBaru: Double,
    val logStok: LogStok
)

internal object MenuDaoTxHelper {

    suspend fun updateProdukJadiStok(
        dao: MenuDao,
        menuId: Long,
        nama: String,
        stokBaru: Double,
        hppBaru: Long,
        stokMinimumBaru: Double
    ): Menu {
        val cleanNama = validateProdukJadiStokInput(nama, stokBaru, hppBaru, stokMinimumBaru)
        val existing = dao.getMenuById(menuId)
            ?: throw IllegalArgumentException("Produk jadi tidak ditemukan")
        val updated = buildUpdatedProdukJadi(existing, cleanNama, stokBaru, hppBaru, stokMinimumBaru)
        dao.updateMenu(updated)
        return updated
    }

    suspend fun saveMenuWithResep(
        dao: MenuDao,
        params: SaveMenuParams
    ): Long {
        val targetId = if (params.menuId == null || params.menuId == 0L) {
            insertNewMenuWithLog(dao, params)
        } else {
            updateExistingMenuWithLog(dao, params)
        }
        persistMenuRelations(dao, targetId, params)
        return targetId
    }

    suspend fun restockProdukJadi(
        dao: MenuDao,
        menuId: Long,
        jumlahTambah: Double,
        hargaBeliPerPcs: Long,
        stokMinimumBaru: Double?
    ): Menu {
        validateRestockProdukJadiInput(jumlahTambah, hargaBeliPerPcs)
        val existing = dao.getMenuById(menuId)
            ?: throw IllegalArgumentException("Produk jadi tidak ditemukan")
        val plan = buildRestockProdukPlan(existing, jumlahTambah, hargaBeliPerPcs, stokMinimumBaru)
        dao.updateStokDanHppDanMinimumProdukJadi(
            menuId = plan.menuId,
            stokBaru = plan.totalStokBaru,
            hppBaru = plan.hppRataRataBaru,
            stokMinimumBaru = plan.finalStokMinimum,
            updatedAt = plan.now
        )
        dao.insertLogStok(plan.logStok)
        return plan.updatedMenu
    }

    suspend fun catatWasteProdukJadi(
        dao: MenuDao,
        menuId: Long,
        jumlahRusak: Double,
        alasan: String
    ): LogWaste {
        require(jumlahRusak > 0.0) { "Jumlah rusak harus lebih dari 0" }
        val existing = dao.getMenuById(menuId)
            ?: throw IllegalArgumentException("Produk jadi tidak ditemukan")
        val plan = buildWasteProdukPlan(existing, jumlahRusak, alasan)
        dao.updateStokLangsung(menuId, plan.stokBaru)
        val logId = dao.insertLogWaste(plan.logWaste)
        return plan.logWaste.copy(id = logId)
    }

    suspend fun saveAddOnWithResep(
        dao: MenuDao,
        addOnId: Long?,
        nama: String,
        hargaTambahan: Long,
        komposisi: List<Pair<Long, Double>>
    ): Long {
        val targetId = if (addOnId == null || addOnId == 0L) {
            dao.insertAddOn(
                AddOn(
                    nama = nama.trim(),
                    hargaTambahan = hargaTambahan,
                    updatedAt = System.currentTimeMillis()
                )
            )
        } else {
            val existing = dao.getAddOnById(addOnId)
            dao.updateAddOn(
                buildUpdatedAddOn(addOnId, nama, hargaTambahan, existing?.isActive ?: true)
            )
            dao.deleteResepAddOnByAddOnId(addOnId)
            addOnId
        }
        if (komposisi.isNotEmpty()) {
            dao.insertResepAddOn(buildResepAddOnList(targetId, komposisi))
        }
        return targetId
    }

    suspend fun stockOpnameMassalProdukJadi(
        dao: MenuDao,
        entries: List<OpnameProdukEntry>
    ): Int {
        val now = System.currentTimeMillis()
        var updatedCount = 0
        for (entry in entries) {
            val existing = dao.getMenuById(entry.menuId) ?: continue
            val plan = buildOpnameProdukPlan(existing, entry.stokFisik, now) ?: continue
            dao.updateStokLangsung(existing.id, plan.stokBaru)
            dao.insertLogStok(plan.logStok)
            updatedCount++
        }
        return updatedCount
    }

    private suspend fun insertNewMenuWithLog(
        dao: MenuDao,
        params: SaveMenuParams
    ): Long {
        val now = System.currentTimeMillis()
        val newId = dao.insertMenu(buildNewMenuEntity(params, now))
        val initialLog = buildInitialProdukJadiLog(newId, params, now)
        if (initialLog != null) {
            dao.insertLogStok(initialLog)
        }
        return newId
    }

    private suspend fun updateExistingMenuWithLog(
        dao: MenuDao,
        params: SaveMenuParams
    ): Long {
        val targetId = params.menuId ?: return 0L
        val now = System.currentTimeMillis()
        val previousMenu = dao.getMenuById(targetId)
        dao.updateMenu(buildUpdatedMenuEntity(previousMenu, targetId, params, now))
        dao.deleteResepMenuByMenuId(targetId)
        dao.deleteMenuAddOnRefsByMenuId(targetId)
        val restockLog = buildUpdateProdukJadiLog(targetId, previousMenu, params, now)
        if (restockLog != null) {
            dao.insertLogStok(restockLog)
        }
        return targetId
    }

    private suspend fun persistMenuRelations(
        dao: MenuDao,
        targetId: Long,
        params: SaveMenuParams
    ) {
        if (!params.isProdukJadi && params.komposisi.isNotEmpty()) {
            dao.insertResepMenu(buildResepMenuList(targetId, params.komposisi))
        }
        if (params.hasAddOn && params.allowedAddOnIds.isNotEmpty()) {
            dao.insertMenuAddOnRefs(buildMenuAddOnRefs(targetId, params.allowedAddOnIds))
        }
    }

    private fun validateProdukJadiStokInput(
        nama: String,
        stokBaru: Double,
        hppBaru: Long,
        stokMinimumBaru: Double
    ): String {
        val cleanNama = nama.trim()
        require(cleanNama.isNotEmpty()) { "Nama produk jadi wajib diisi" }
        require(!stokBaru.isNaN() && !stokBaru.isInfinite()) { "Stok tidak valid" }
        require(hppBaru >= 0L) { "Harga modal tidak boleh negatif" }
        require(stokMinimumBaru >= 0.0) { "Batas minimum tidak boleh negatif" }
        return cleanNama
    }

    private fun buildUpdatedProdukJadi(
        existing: Menu,
        cleanNama: String,
        stokBaru: Double,
        hppBaru: Long,
        stokMinimumBaru: Double
    ): Menu {
        require(existing.isProdukJadi) { "Menu ini bukan produk jadi" }
        return existing.copy(
            cloudId = existing.cloudId.trim().ifBlank { UUID.randomUUID().toString() },
            nama = cleanNama,
            stokLangsung = stokBaru,
            hppLangsung = hppBaru,
            stokMinimumLangsung = stokMinimumBaru,
            updatedAt = System.currentTimeMillis()
        )
    }

    private fun buildNewMenuEntity(params: SaveMenuParams, now: Long): Menu = Menu(
        cloudId = UUID.randomUUID().toString(),
        nama = params.cleanNama,
        kategori = params.kategori,
        hargaJual = params.hargaJual,
        hasAddOn = params.hasAddOn,
        isProdukJadi = params.isProdukJadi,
        stokLangsung = params.cleanStok,
        stokMinimumLangsung = params.cleanMinStok,
        hppLangsung = params.cleanHpp,
        updatedAt = now
    )

    private fun buildUpdatedMenuEntity(
        previousMenu: Menu?,
        targetId: Long,
        params: SaveMenuParams,
        now: Long
    ): Menu = Menu(
        id = targetId,
        cloudId = previousMenu?.cloudId?.trim()?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
        nama = params.cleanNama,
        kategori = params.kategori,
        hargaJual = params.hargaJual,
        isActive = previousMenu?.isActive ?: true,
        isAvailable = previousMenu?.isAvailable ?: true,
        hasAddOn = params.hasAddOn,
        isProdukJadi = params.isProdukJadi,
        stokLangsung = params.cleanStok,
        stokMinimumLangsung = params.cleanMinStok,
        hppLangsung = params.cleanHpp,
        updatedAt = now
    )

    private fun buildInitialProdukJadiLog(
        newId: Long,
        params: SaveMenuParams,
        now: Long
    ): LogStok? {
        if (!params.isProdukJadi || params.cleanStok <= 0.0) return null
        return LogStok(
            itemId = newId,
            namaItem = params.cleanNama,
            satuan = "pcs",
            tipeAksi = "INPUT_STOK",
            kategoriItem = "Produk Jadi",
            jumlahTambah = params.cleanStok,
            stokSebelum = 0.0,
            stokSesudah = params.cleanStok,
            totalHargaBeli = (params.cleanStok * params.cleanHpp).roundToLong(),
            waktu = now
        )
    }

    private fun buildUpdateProdukJadiLog(
        menuId: Long,
        previousMenu: Menu?,
        params: SaveMenuParams,
        now: Long
    ): LogStok? {
        if (!params.isProdukJadi || params.cleanStok <= 0.0) return null
        val prevStok = if (previousMenu?.isProdukJadi == true) previousMenu.stokLangsung else 0.0
        val delta = params.cleanStok - prevStok
        if (delta <= 0.0) return null
        return LogStok(
            itemId = menuId,
            namaItem = params.cleanNama,
            satuan = "pcs",
            tipeAksi = if (previousMenu?.isProdukJadi == true && prevStok > 0.0) "RESTOCK" else "INPUT_STOK",
            kategoriItem = "Produk Jadi",
            jumlahTambah = delta,
            stokSebelum = prevStok,
            stokSesudah = params.cleanStok,
            totalHargaBeli = (delta * params.cleanHpp).roundToLong(),
            waktu = now
        )
    }

    private fun buildResepMenuList(
        menuId: Long,
        komposisi: List<Pair<Long, Double>>
    ): List<ResepMenu> = komposisi.map { (bahanId, qty) ->
        ResepMenu(menuId = menuId, bahanId = bahanId, jumlahPakai = qty)
    }

    private fun buildMenuAddOnRefs(
        menuId: Long,
        allowedAddOnIds: List<Long>
    ): List<MenuAddOnCrossRef> = allowedAddOnIds.distinct().map { addOnId ->
        MenuAddOnCrossRef(menuId = menuId, addOnId = addOnId)
    }

    private fun validateRestockProdukJadiInput(
        jumlahTambah: Double,
        hargaBeliPerPcs: Long
    ) {
        require(jumlahTambah > 0.0) { "Jumlah restock harus lebih dari 0" }
        require(hargaBeliPerPcs >= 0L) { "Harga beli tidak valid" }
    }

    private fun buildRestockProdukPlan(
        existing: Menu,
        jumlahTambah: Double,
        hargaBeliPerPcs: Long,
        stokMinimumBaru: Double?
    ): RestockProdukPlan {
        require(existing.isProdukJadi) { "Menu ini bukan produk jadi" }
        val stokSebelum = existing.stokLangsung
        val totalStokBaru = stokSebelum + jumlahTambah
        val stokLamaPositif = stokSebelum.coerceAtLeast(0.0)
        val totalBasisModal = stokLamaPositif + jumlahTambah
        val hppRataRataBaru = if (totalBasisModal > 0.0) {
            val totalNilaiLama = stokLamaPositif * existing.hppLangsung.coerceAtLeast(0L).toDouble()
            val totalNilaiBaru = jumlahTambah * hargaBeliPerPcs.toDouble()
            ((totalNilaiLama + totalNilaiBaru) / totalBasisModal).roundToLong()
        } else {
            hargaBeliPerPcs
        }
        val finalStokMinimum = (stokMinimumBaru ?: existing.stokMinimumLangsung).coerceAtLeast(0.0)
        val now = System.currentTimeMillis()
        val logStok = LogStok(
            itemId = existing.id,
            namaItem = existing.nama,
            satuan = "pcs",
            tipeAksi = "RESTOCK",
            kategoriItem = "Produk Jadi",
            jumlahTambah = jumlahTambah,
            stokSebelum = stokSebelum,
            stokSesudah = totalStokBaru,
            totalHargaBeli = (jumlahTambah * hargaBeliPerPcs).roundToLong(),
            waktu = now
        )
        val updatedMenu = existing.copy(
            stokLangsung = totalStokBaru,
            hppLangsung = hppRataRataBaru,
            stokMinimumLangsung = finalStokMinimum,
            updatedAt = now
        )
        return RestockProdukPlan(
            menuId = existing.id,
            totalStokBaru = totalStokBaru,
            hppRataRataBaru = hppRataRataBaru,
            finalStokMinimum = finalStokMinimum,
            now = now,
            logStok = logStok,
            updatedMenu = updatedMenu
        )
    }

    private fun buildWasteProdukPlan(
        existing: Menu,
        jumlahRusak: Double,
        alasan: String
    ): WasteProdukPlan {
        require(existing.isProdukJadi) { "Menu ini bukan produk jadi" }
        require(jumlahRusak <= existing.stokLangsung + 1e-6) {
            "Jumlah waste ($jumlahRusak) melebihi sisa stok (${existing.stokLangsung} pcs)"
        }
        val stokBaru = (existing.stokLangsung - jumlahRusak).coerceAtLeast(0.0)
        val kerugian = (jumlahRusak * existing.hppLangsung.coerceAtLeast(0L)).roundToLong()
        val logWaste = LogWaste(
            bahanId = existing.id,
            namaBahan = "${existing.nama} (Produk Jadi)",
            satuan = "pcs",
            jumlahRusak = jumlahRusak,
            nilaiKerugianHpp = kerugian,
            alasan = alasan.ifBlank { "Rusak / Kedaluwarsa" },
            waktu = System.currentTimeMillis()
        )
        return WasteProdukPlan(stokBaru = stokBaru, logWaste = logWaste)
    }

    private fun buildUpdatedAddOn(
        addOnId: Long,
        nama: String,
        hargaTambahan: Long,
        isActive: Boolean
    ): AddOn = AddOn(
        id = addOnId,
        nama = nama.trim(),
        hargaTambahan = hargaTambahan,
        isActive = isActive,
        updatedAt = System.currentTimeMillis()
    )

    private fun buildResepAddOnList(
        addOnId: Long,
        komposisi: List<Pair<Long, Double>>
    ): List<ResepAddOn> = komposisi.map { (bahanId, qty) ->
        ResepAddOn(addOnId = addOnId, bahanId = bahanId, jumlahPakai = qty)
    }

    private fun buildOpnameProdukPlan(
        existing: Menu,
        stokFisik: Double,
        now: Long
    ): OpnameProdukPlan? {
        if (!existing.isProdukJadi) return null
        val stokLama = existing.stokLangsung
        val delta = stokFisik - stokLama
        if (abs(delta) <= 1e-6) return null
        return OpnameProdukPlan(
            stokBaru = stokFisik,
            logStok = LogStok(
                itemId = existing.id,
                namaItem = existing.nama,
                satuan = "pcs",
                tipeAksi = "OPNAME",
                kategoriItem = "Produk Jadi",
                jumlahTambah = delta,
                stokSebelum = stokLama,
                stokSesudah = stokFisik,
                totalHargaBeli = 0L,
                waktu = now
            )
        )
    }
}
