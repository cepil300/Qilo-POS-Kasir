package com.example.data.local.dao

import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.DetailTransaksi
import com.example.data.local.entity.Menu
import com.example.data.local.entity.PotonganBahanItem
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.local.entity.effectiveQris
import com.example.data.local.entity.effectiveTunai
import com.example.util.CashRoundingHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

internal data class CheckoutParams(
    val items: List<CheckoutLineRequest>,
    val tipeDiskon: String,
    val nilaiDiskon: Long,
    val metodePembayaran: String,
    val uangDiterimaInput: Long,
    val namaPelanggan: String,
    val holdOrderId: Long?,
    val namaKasir: String,
    val tipePesanan: String,
    val nomorMeja: String,
    val pajakPersen: Double,
    val serviceChargePersen: Double,
    val nominalTunaiSplitInput: Long,
    val activeShiftDeviceId: String = "",
    val nomorStrukOverride: String? = null,
    val keteranganDiskon: String = "",
    val cashRoundingStep: Int = 0,
    val cashRoundingMode: String = "NEAREST"
)

private class CheckoutStockSnapshot(
    val menuSnapshotMap: Map<Long, Menu>,
    val totalKebutuhanProdukJadi: Map<Long, Double>,
    val totalKebutuhanBahan: Map<Long, Double>,
    val itemKebutuhanList: List<Map<Long, Double>>,
    val bahanSnapshotMap: Map<Long, BahanBaku>
)

private class PreparedCheckoutData(
    val transaksi: Transaksi,
    val detailEntities: List<DetailTransaksi>
)

private data class PaymentBreakdown(
    val nominalTunai: Long,
    val nominalQris: Long,
    val uangDiterima: Long,
    val kembalian: Long
)

internal object TransaksiDaoTxHelper {

    suspend fun voidTransaksi(
        dao: TransaksiDao,
        transaksiId: Long,
        alasan: String,
        voidOleh: String,
        kembalikanStok: Boolean,
        activeShiftDeviceId: String = ""
    ): TransaksiWithDetails {
        val twd = dao.getTransaksiWithDetailsById(transaksiId)
            ?: throw IllegalArgumentException("Transaksi tidak ditemukan")
        require(!twd.transaksi.isVoid) { "Transaksi ini sudah di-void sebelumnya" }

        val now = System.currentTimeMillis()
        if (kembalikanStok) {
            restoreStockForVoid(dao, twd.details, now)
        }

        val cleanAlasan = alasan.trim().ifBlank { "Dibatalkan oleh Pemilik" }
        val cleanOleh = voidOleh.trim().ifBlank { "Pemilik" }
        dao.markTransaksiVoid(
            id = transaksiId,
            alasan = cleanAlasan,
            waktu = now,
            voidOleh = cleanOleh
        )
        refreshActiveShiftInTx(dao, activeShiftDeviceId, now)

        return dao.getTransaksiWithDetailsById(transaksiId)
            ?: buildFallbackVoidedTransaksi(twd, cleanAlasan, now, cleanOleh)
    }

    suspend fun prosesCheckout(
        dao: TransaksiDao,
        params: CheckoutParams
    ): TransaksiWithDetails {
        require(params.items.isNotEmpty()) { "Keranjang belanja kosong" }
        val snapshot = prepareCheckoutStockSnapshot(dao, params.items)
        val now = System.currentTimeMillis()
        deductCheckoutStock(dao, snapshot, now)
        val prepared = buildCheckoutRecords(params, snapshot, now)
        val saved = persistCheckoutRecords(dao, prepared, params.holdOrderId)
        refreshActiveShiftInTx(dao, params.activeShiftDeviceId, now)
        return saved
    }

    private suspend fun refreshActiveShiftInTx(
        dao: TransaksiDao,
        deviceId: String,
        now: Long
    ) {
        val cleanDeviceId = deviceId.trim()
        val active = dao.findActiveShiftForTx(cleanDeviceId) ?: return
        if (active.status != "BUKA") return
        val sales = dao.getTransaksiSinceOnce(active.waktuBuka)
            .filter { !it.transaksi.isVoid }
        val pengeluaran = dao.getPengeluaranSinceOnce(active.waktuBuka)
        val penjualanTunai = sales.sumOf { it.transaksi.effectiveTunai() }
        val penjualanQris = sales.sumOf { it.transaksi.effectiveQris() }
        val kasKecilCash = pengeluaran
            .filter { !it.metodePembayaran.equals("QRIS", ignoreCase = true) }
            .sumOf { it.nominal }
        val uangDiharapkan = active.modalAwal + penjualanTunai - kasKecilCash
        val resolvedDeviceId = active.deviceId.ifBlank { cleanDeviceId }
        if (penjualanTunai != active.totalPenjualanTunai ||
            penjualanQris != active.totalPenjualanQris ||
            kasKecilCash != active.totalKasKecilCash ||
            uangDiharapkan != active.uangDiharapkan ||
            sales.size != active.jumlahTransaksi ||
            resolvedDeviceId != active.deviceId
        ) {
            dao.updateShiftTotalsInTx(
                shiftId = active.id,
                penjualanTunai = penjualanTunai,
                penjualanQris = penjualanQris,
                kasKecilCash = kasKecilCash,
                uangDiharapkan = uangDiharapkan,
                jumlahTransaksi = sales.size,
                resolvedDeviceId = resolvedDeviceId,
                updatedAt = now
            )
        }
    }

    suspend fun clearAllTransaksiData(dao: TransaksiDao) {
        dao.deleteAllDetailTransaksi()
        dao.deleteAllTransaksi()
        dao.deleteAllHoldOrders()
        dao.deleteAllPengeluaranKas()
        dao.deleteAllLogWaste()
        dao.deleteAllLogStok()
    }

    private suspend fun restoreStockForVoid(
        dao: TransaksiDao,
        details: List<DetailTransaksi>,
        now: Long
    ) {
        for (detail in details) {
            val potongan = PotonganBahanItem.fromJson(detail.rincianPotongBahan)
            for (item in potongan) {
                restoreSinglePotonganItem(dao, item, now)
            }
        }
    }

    private suspend fun restoreSinglePotonganItem(
        dao: TransaksiDao,
        item: PotonganBahanItem,
        now: Long
    ) {
        if (item.jumlahTerpotong <= 0.0) return
        if (item.bahanId < 0L) {
            val menuId = -item.bahanId
            val menu = dao.findMenuById(menuId)
            if (menu != null && menu.isProdukJadi) {
                dao.updateStokMenuLangsung(
                    menuId = menuId,
                    stokBaru = menu.stokLangsung + item.jumlahTerpotong,
                    updatedAt = now
                )
            }
        } else if (item.bahanId > 0L) {
            val bahan = dao.findBahanById(item.bahanId)
            if (bahan != null) {
                dao.updateStokBahan(
                    bahanId = item.bahanId,
                    stokBaru = bahan.stok + item.jumlahTerpotong,
                    updatedAt = now
                )
            }
        }
    }

    private fun buildFallbackVoidedTransaksi(
        twd: TransaksiWithDetails,
        cleanAlasan: String,
        now: Long,
        cleanOleh: String
    ): TransaksiWithDetails = twd.copy(
        transaksi = twd.transaksi.copy(
            isVoid = true,
            alasanVoid = cleanAlasan,
            waktuVoid = now,
            voidOleh = cleanOleh,
            isSynced = false
        )
    )

    private suspend fun prepareCheckoutStockSnapshot(
        dao: TransaksiDao,
        items: List<CheckoutLineRequest>
    ): CheckoutStockSnapshot {
        val menuSnapshotMap = mutableMapOf<Long, Menu>()
        val totalKebutuhanProdukJadi = mutableMapOf<Long, Double>()
        val totalKebutuhanBahan = mutableMapOf<Long, Double>()
        val itemKebutuhanList = mutableListOf<Map<Long, Double>>()

        for (line in items) {
            val menu = menuSnapshotMap[line.menuId] ?: dao.findMenuById(line.menuId)?.also {
                menuSnapshotMap[line.menuId] = it
            }
            val perUnitKebutuhan = mutableMapOf<Long, Double>()
            if (menu != null && menu.isProdukJadi) {
                accumulateProdukJadiNeed(totalKebutuhanProdukJadi, menu.id, line.qty)
            } else {
                for (resep in dao.getResepMenuRaw(line.menuId)) {
                    accumulateBahanNeed(perUnitKebutuhan, resep.bahanId, resep.jumlahPakai)
                }
            }
            for (addOnId in line.addOnIds) {
                for (resep in dao.getResepAddOnRaw(addOnId)) {
                    accumulateBahanNeed(perUnitKebutuhan, resep.bahanId, resep.jumlahPakai)
                }
            }
            itemKebutuhanList.add(
                registerLineNeeds(perUnitKebutuhan, line.qty, totalKebutuhanBahan)
            )
        }

        validateProdukJadiStock(menuSnapshotMap, totalKebutuhanProdukJadi)
        val bahanSnapshotMap = loadAndValidateBahanStock(dao, totalKebutuhanBahan)

        return CheckoutStockSnapshot(
            menuSnapshotMap = menuSnapshotMap,
            totalKebutuhanProdukJadi = totalKebutuhanProdukJadi,
            totalKebutuhanBahan = totalKebutuhanBahan,
            itemKebutuhanList = itemKebutuhanList,
            bahanSnapshotMap = bahanSnapshotMap
        )
    }

    private suspend fun loadAndValidateBahanStock(
        dao: TransaksiDao,
        totalKebutuhanBahan: Map<Long, Double>
    ): Map<Long, BahanBaku> {
        val bahanSnapshotMap = mutableMapOf<Long, BahanBaku>()
        for ((bahanId, dibutuhkan) in totalKebutuhanBahan) {
            val bahan = dao.findBahanById(bahanId)
                ?: throw InsufficientStockException("Bahan baku dengan ID $bahanId tidak ditemukan")
            ensureBahanStockSufficient(bahan, dibutuhkan)
            bahanSnapshotMap[bahanId] = bahan
        }
        return bahanSnapshotMap
    }

    private suspend fun deductCheckoutStock(
        dao: TransaksiDao,
        snapshot: CheckoutStockSnapshot,
        now: Long
    ) {
        for ((menuId, dibutuhkan) in snapshot.totalKebutuhanProdukJadi) {
            val menu = snapshot.menuSnapshotMap.getValue(menuId)
            dao.updateStokMenuLangsung(menuId, (menu.stokLangsung - dibutuhkan).coerceAtLeast(0.0), now)
        }
        for ((bahanId, dibutuhkan) in snapshot.totalKebutuhanBahan) {
            val bahan = snapshot.bahanSnapshotMap.getValue(bahanId)
            dao.updateStokBahan(bahanId, (bahan.stok - dibutuhkan).coerceAtLeast(0.0), now)
        }
    }

    private suspend fun persistCheckoutRecords(
        dao: TransaksiDao,
        prepared: PreparedCheckoutData,
        holdOrderId: Long?
    ): TransaksiWithDetails {
        val transaksiId = dao.insertTransaksi(prepared.transaksi)
        val savedDetails = prepared.detailEntities.map { it.copy(transaksiId = transaksiId) }
        dao.insertDetails(savedDetails)

        if (holdOrderId != null) {
            dao.deleteHoldOrderById(holdOrderId)
        }

        return dao.getTransaksiWithDetailsById(transaksiId)
            ?: TransaksiWithDetails(prepared.transaksi.copy(id = transaksiId), savedDetails)
    }

    private fun accumulateProdukJadiNeed(
        map: MutableMap<Long, Double>,
        menuId: Long,
        qty: Int
    ) {
        map[menuId] = (map[menuId] ?: 0.0) + qty.toDouble()
    }

    private fun accumulateBahanNeed(
        map: MutableMap<Long, Double>,
        bahanId: Long,
        qty: Double
    ) {
        map[bahanId] = (map[bahanId] ?: 0.0) + qty
    }

    private fun registerLineNeeds(
        perUnitKebutuhan: Map<Long, Double>,
        qty: Int,
        totalKebutuhanBahan: MutableMap<Long, Double>
    ): Map<Long, Double> {
        val lineKebutuhan = mutableMapOf<Long, Double>()
        for ((bahanId, perUnitQty) in perUnitKebutuhan) {
            val totalLineQty = perUnitQty * qty
            lineKebutuhan[bahanId] = totalLineQty
            totalKebutuhanBahan[bahanId] = (totalKebutuhanBahan[bahanId] ?: 0.0) + totalLineQty
        }
        return lineKebutuhan
    }

    private fun validateProdukJadiStock(
        menuSnapshotMap: Map<Long, Menu>,
        totalKebutuhanProdukJadi: Map<Long, Double>
    ) {
        for ((menuId, dibutuhkan) in totalKebutuhanProdukJadi) {
            val menu = menuSnapshotMap.getValue(menuId)
            if (menu.stokLangsung + 1e-6 < dibutuhkan) {
                val sisaFormatted = formatQtyForError(menu.stokLangsung)
                val butuhFormatted = formatQtyForError(dibutuhkan)
                throw InsufficientStockException(
                    "Stok ${menu.nama} tidak cukup! Butuh $butuhFormatted pcs, tersisa $sisaFormatted pcs."
                )
            }
        }
    }

    private fun ensureBahanStockSufficient(bahan: BahanBaku, dibutuhkan: Double) {
        if (bahan.stok + 1e-6 < dibutuhkan) {
            val sisaFormatted = formatQtyForError(bahan.stok)
            val butuhFormatted = formatQtyForError(dibutuhkan)
            throw InsufficientStockException(
                "Stok ${bahan.nama} tidak cukup! Butuh $butuhFormatted ${bahan.satuan}, tersisa $sisaFormatted ${bahan.satuan}."
            )
        }
    }

    private fun formatQtyForError(value: Double): String = if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }

    private fun buildCheckoutRecords(
        params: CheckoutParams,
        snapshot: CheckoutStockSnapshot,
        now: Long
    ): PreparedCheckoutData {
        var subtotal = 0L
        var totalHpp = 0L
        val detailEntities = mutableListOf<DetailTransaksi>()

        params.items.forEachIndexed { index, line ->
            val unitPrice = line.hargaMenu + line.hargaTambahanAddOn
            val lineSubtotal = unitPrice * line.qty
            subtotal += lineSubtotal

            val menu = snapshot.menuSnapshotMap[line.menuId]
            val lineKebutuhan = snapshot.itemKebutuhanList[index]
            val potonganList = mutableListOf<PotonganBahanItem>()
            var lineHpp = 0L

            if (menu != null && menu.isProdukJadi) {
                val hppProdukJadi = menu.hppLangsung.coerceAtLeast(0L) * line.qty
                lineHpp += hppProdukJadi
                potonganList.add(
                    PotonganBahanItem(
                        bahanId = -menu.id,
                        namaBahan = "${menu.nama} (Produk Jadi)",
                        satuan = "pcs",
                        jumlahTerpotong = line.qty.toDouble(),
                        nilaiHpp = hppProdukJadi
                    )
                )
            }

            for ((bahanId, qtyTerpotong) in lineKebutuhan) {
                val bahan = snapshot.bahanSnapshotMap.getValue(bahanId)
                val hppBahan = (qtyTerpotong * bahan.hargaModalPerSatuan).roundToLong()
                lineHpp += hppBahan
                potonganList.add(
                    PotonganBahanItem(
                        bahanId = bahanId,
                        namaBahan = bahan.nama,
                        satuan = bahan.satuan,
                        jumlahTerpotong = qtyTerpotong,
                        nilaiHpp = hppBahan
                    )
                )
            }

            val hppPerUnit = if (line.qty > 0) (lineHpp.toDouble() / line.qty).roundToLong() else 0L
            totalHpp += lineHpp

            detailEntities.add(
                DetailTransaksi(
                    transaksiId = 0L,
                    menuId = line.menuId,
                    namaMenu = line.namaMenu,
                    qty = line.qty,
                    hargaSatuanMenu = line.hargaMenu,
                    addOnsSummary = line.addOnsSummary,
                    hargaTambahanAddOn = line.hargaTambahanAddOn,
                    catatan = line.catatan,
                    subtotalItem = lineSubtotal,
                    hppPerUnit = hppPerUnit,
                    totalHppItem = lineHpp,
                    rincianPotongBahan = PotonganBahanItem.toJson(potonganList)
                )
            )
        }

        val diskonRupiah = when (params.tipeDiskon) {
            "PERSEN" -> ((subtotal * params.nilaiDiskon.coerceIn(0L, 100L)) / 100.0).roundToLong()
            else -> params.nilaiDiskon.coerceIn(0L, subtotal)
        }.coerceIn(0L, subtotal)
        val cleanKeteranganDiskon = if (diskonRupiah > 0L) params.keteranganDiskon.trim() else ""
        val setelahDiskon = (subtotal - diskonRupiah).coerceAtLeast(0L)
        val cleanServicePersen = params.serviceChargePersen.coerceIn(0.0, 100.0)
        val cleanPajakPersen = params.pajakPersen.coerceIn(0.0, 100.0)
        val serviceChargeRupiah = ((setelahDiskon * cleanServicePersen) / 100.0).roundToLong()
        val pajakRupiah = (((setelahDiskon + serviceChargeRupiah) * cleanPajakPersen) / 100.0).roundToLong()
        val totalSebelumPembulatan = (setelahDiskon + serviceChargeRupiah + pajakRupiah).coerceAtLeast(0L)
        val rounding = CashRoundingHelper.calculate(
            rawTotal = totalSebelumPembulatan,
            metodePembayaran = params.metodePembayaran,
            step = params.cashRoundingStep,
            modeCode = params.cashRoundingMode
        )
        val totalBayar = rounding.roundedTotal

        val payment = calculatePaymentBreakdown(
            metodePembayaran = params.metodePembayaran,
            totalBayar = totalBayar,
            uangDiterimaInput = params.uangDiterimaInput,
            nominalTunaiSplitInput = params.nominalTunaiSplitInput
        )

        val explicitNomorStruk = params.nomorStrukOverride?.trim()?.takeIf { it.isNotBlank() }
        val nomorStruk = if (explicitNomorStruk != null) {
            explicitNomorStruk
        } else {
            val datePart = SimpleDateFormat("yyMMdd", Locale.getDefault()).format(Date(now))
            val timePart = SimpleDateFormat("HHmmss", Locale.getDefault()).format(Date(now))
            "KK-$datePart-$timePart"
        }

        val cleanTipePesanan = params.tipePesanan.trim().ifBlank { "Dine-In" }
        val cleanNomorMeja = if (cleanTipePesanan == "Dine-In") params.nomorMeja.trim() else ""

        val transaksi = Transaksi(
            nomorStruk = nomorStruk,
            waktuTransaksi = now,
            subtotal = subtotal,
            tipeDiskon = params.tipeDiskon,
            nilaiDiskon = params.nilaiDiskon,
            diskonRupiah = diskonRupiah,
            totalBayar = totalBayar,
            totalHpp = totalHpp,
            metodePembayaran = params.metodePembayaran,
            uangDiterima = payment.uangDiterima,
            kembalian = payment.kembalian,
            namaPelanggan = params.namaPelanggan.trim(),
            namaKasir = params.namaKasir.trim().ifBlank { "Pemilik" },
            tipePesanan = cleanTipePesanan,
            nomorMeja = cleanNomorMeja,
            pajakPersen = cleanPajakPersen,
            pajakRupiah = pajakRupiah,
            serviceChargePersen = cleanServicePersen,
            serviceChargeRupiah = serviceChargeRupiah,
            nominalTunai = payment.nominalTunai,
            nominalQris = payment.nominalQris,
            pembulatanRupiah = rounding.pembulatanRupiah,
            keteranganDiskon = cleanKeteranganDiskon
        )

        return PreparedCheckoutData(
            transaksi = transaksi,
            detailEntities = detailEntities
        )
    }

    private fun calculatePaymentBreakdown(
        metodePembayaran: String,
        totalBayar: Long,
        uangDiterimaInput: Long,
        nominalTunaiSplitInput: Long
    ): PaymentBreakdown = when {
        metodePembayaran.equals("Tunai", ignoreCase = true) -> {
            require(uangDiterimaInput >= totalBayar) {
                "Uang diterima kurang dari total bayar"
            }
            PaymentBreakdown(
                nominalTunai = totalBayar,
                nominalQris = 0L,
                uangDiterima = uangDiterimaInput,
                kembalian = (uangDiterimaInput - totalBayar).coerceAtLeast(0L)
            )
        }
        metodePembayaran.equals("Tunai + QRIS", ignoreCase = true) -> {
            require(totalBayar >= 2L && nominalTunaiSplitInput in 1L until totalBayar) {
                "Nominal Tunai split harus antara Rp 1 dan kurang dari total bayar"
            }
            PaymentBreakdown(
                nominalTunai = nominalTunaiSplitInput,
                nominalQris = totalBayar - nominalTunaiSplitInput,
                uangDiterima = totalBayar,
                kembalian = 0L
            )
        }
        else -> {
            PaymentBreakdown(
                nominalTunai = 0L,
                nominalQris = totalBayar,
                uangDiterima = totalBayar,
                kembalian = 0L
            )
        }
    }
}
