package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.local.entity.HoldOrder
import com.example.data.local.entity.HoldOrderItemDraft
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.ShiftKasir
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.local.entity.resolvedNamaPemilik
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

enum class ThermalPrintTarget {
    CUSTOMER_RECEIPT,
    KITCHEN_TICKET
}

data class KitchenTicketItem(
    val namaMenu: String,
    val qty: Int,
    val addOnsSummary: String = "",
    val catatan: String = ""
)

data class KitchenTicketData(
    val orderNumber: String,
    val timestampMillis: Long,
    val namaKasir: String,
    val tipePesanan: String,
    val nomorMeja: String,
    val namaPelanggan: String,
    val statusLabel: String,
    val isVoid: Boolean = false,
    val items: List<KitchenTicketItem>
)

data class ZReportData(
    val shiftId: Long = 0L,
    val namaKasir: String,
    val waktuBuka: Long,
    val waktuTutup: Long,
    val modalAwal: Long,
    val penjualanTunai: Long,
    val penjualanQris: Long,
    val kasKecilCash: Long,
    val uangDiharapkan: Long,
    val uangFisikAktual: Long,
    val selisih: Long,
    val jumlahTransaksi: Int,
    val catatanBuka: String = "",
    val catatanTutup: String = "",
    val useModalAwal: Boolean = true
) {
    val totalOmzet: Long
        get() = penjualanTunai + penjualanQris
}

data class PairedPrinterDevice(
    val name: String,
    val address: String,
    val device: BluetoothDevice
)

data class AutoCheckoutPrintRoute(
    val cashierPrinterAddress: String = "",
    val printCustomerReceipt: Boolean = false,
    val customerReceiptCopies: Int = 1,
    val kitchenPrinterAddress: String = "",
    val printKitchenTicket: Boolean = false,
    val combineOnSamePrinter: Boolean = false
) {
    val hasAnyJob: Boolean
        get() = (printCustomerReceipt && cashierPrinterAddress.isNotBlank()) ||
            (printKitchenTicket && kitchenPrinterAddress.isNotBlank())
}

/**
 * Helper class untuk koneksi dan pencetakan struk ke Printer Thermal Bluetooth 58mm (ESC/POS).
 */
object BluetoothPrinterHelper {

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private const val PAPER_WIDTH_CHARS = 32
    private val addOnPriceSuffixRegex = Regex("""\s*\(\s*\+?\s*Rp[\d.,\s]*\)""", RegexOption.IGNORE_CASE)

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun getPairedPrinters(context: Context): Result<List<PairedPrinterDevice>> {
        if (!hasBluetoothPermission(context)) {
            return Result.failure(SecurityException("Izin Bluetooth belum diberikan."))
        }
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter? = bluetoothManager?.adapter
        if (adapter == null) {
            return Result.failure(IllegalStateException("Perangkat tidak mendukung Bluetooth."))
        }
        if (!adapter.isEnabled) {
            return Result.failure(IllegalStateException("Bluetooth sedang mati. Aktifkan Bluetooth terlebih dahulu."))
        }
        val bonded = adapter.bondedDevices.orEmpty().map { device ->
            PairedPrinterDevice(
                name = device.name ?: "Printer Bluetooth",
                address = device.address ?: "-",
                device = device
            )
        }.sortedBy { it.name }
        return Result.success(bonded)
    }

    @SuppressLint("MissingPermission")
    suspend fun printReceipt58mm(
        context: Context,
        printer: PairedPrinterDevice,
        transaksiWithDetails: TransaksiWithDetails,
        pengaturan: PengaturanToko = PengaturanToko(),
        copies: Int = pengaturan.jumlahSalinanStruk.coerceIn(1, 5)
    ): Result<Unit> = sendRawBytes(
        context = context,
        printer = printer,
        payload = buildMultiCopyPayload(
            singleCopy = buildEscPos58mmPayload(transaksiWithDetails, pengaturan),
            copies = copies
        )
    )

    @SuppressLint("MissingPermission")
    suspend fun printKitchenTicket58mm(
        context: Context,
        printer: PairedPrinterDevice,
        transaksiWithDetails: TransaksiWithDetails,
        pengaturan: PengaturanToko = PengaturanToko()
    ): Result<Unit> = sendRawBytes(
        context = context,
        printer = printer,
        payload = buildKitchenTicket58mmPayload(transaksiWithDetails, pengaturan)
    )

    @SuppressLint("MissingPermission")
    suspend fun printKitchenTicket58mm(
        context: Context,
        printer: PairedPrinterDevice,
        holdOrder: HoldOrder,
        pengaturan: PengaturanToko = PengaturanToko()
    ): Result<Unit> = sendRawBytes(
        context = context,
        printer = printer,
        payload = buildKitchenTicket58mmPayload(holdOrder, pengaturan)
    )

    @SuppressLint("MissingPermission")
    suspend fun printZReport58mm(
        context: Context,
        printer: PairedPrinterDevice,
        report: ZReportData,
        pengaturan: PengaturanToko = PengaturanToko()
    ): Result<Unit> = sendRawBytes(
        context = context,
        printer = printer,
        payload = buildZReport58mmPayload(report, pengaturan)
    )

    @SuppressLint("MissingPermission")
    suspend fun printZReport58mm(
        context: Context,
        printer: PairedPrinterDevice,
        shift: ShiftKasir,
        pengaturan: PengaturanToko = PengaturanToko()
    ): Result<Unit> = sendRawBytes(
        context = context,
        printer = printer,
        payload = buildZReport58mmPayload(shift, pengaturan)
    )

    @SuppressLint("MissingPermission")
    suspend fun printAutoCheckoutJobs58mm(
        context: Context,
        printer: PairedPrinterDevice,
        transaksiWithDetails: TransaksiWithDetails,
        pengaturan: PengaturanToko = PengaturanToko()
    ): Result<Unit> {
        val out = ByteArrayOutputStream()
        if (pengaturan.autoPrintStruk) {
            out.write(
                buildMultiCopyPayload(
                    singleCopy = buildEscPos58mmPayload(transaksiWithDetails, pengaturan),
                    copies = pengaturan.jumlahSalinanStruk
                )
            )
        }
        if (pengaturan.autoPrintTiketDapur) {
            out.write(buildKitchenTicket58mmPayload(transaksiWithDetails, pengaturan))
        }
        val payload = out.toByteArray()
        if (payload.isEmpty()) {
            return Result.success(Unit)
        }
        return sendRawBytes(
            context = context,
            printer = printer,
            payload = payload
        )
    }

    fun resolveCashierPrinterAddress(pengaturan: PengaturanToko): String =
        pengaturan.defaultPrinterAddress.trim()

    fun resolveKitchenPrinterAddress(pengaturan: PengaturanToko): String =
        pengaturan.kitchenPrinterAddress.trim().ifBlank { pengaturan.defaultPrinterAddress.trim() }

    fun hasSeparateKitchenPrinter(pengaturan: PengaturanToko): Boolean {
        val cashier = resolveCashierPrinterAddress(pengaturan)
        val kitchen = pengaturan.kitchenPrinterAddress.trim()
        return kitchen.isNotBlank() && !kitchen.equals(cashier, ignoreCase = true)
    }

    fun preferredPrinterAddressFor(
        target: ThermalPrintTarget,
        pengaturan: PengaturanToko
    ): String = when (target) {
        ThermalPrintTarget.CUSTOMER_RECEIPT -> resolveCashierPrinterAddress(pengaturan)
        ThermalPrintTarget.KITCHEN_TICKET -> resolveKitchenPrinterAddress(pengaturan)
    }

    fun planAutoCheckoutPrintRoute(pengaturan: PengaturanToko): AutoCheckoutPrintRoute {
        val cashierAddr = resolveCashierPrinterAddress(pengaturan)
        val kitchenAddr = resolveKitchenPrinterAddress(pengaturan)
        val wantCustomer = pengaturan.autoPrintStruk && cashierAddr.isNotBlank()
        val wantKitchen = pengaturan.autoPrintTiketDapur && kitchenAddr.isNotBlank()
        val combine = wantCustomer && wantKitchen && cashierAddr.equals(kitchenAddr, ignoreCase = true)
        return AutoCheckoutPrintRoute(
            cashierPrinterAddress = cashierAddr,
            printCustomerReceipt = wantCustomer,
            customerReceiptCopies = pengaturan.jumlahSalinanStruk.coerceIn(1, 5),
            kitchenPrinterAddress = kitchenAddr,
            printKitchenTicket = wantKitchen,
            combineOnSamePrinter = combine
        )
    }

    @SuppressLint("MissingPermission")
    suspend fun printAutoCheckoutSplit58mm(
        context: Context,
        transaksiWithDetails: TransaksiWithDetails,
        pengaturan: PengaturanToko = PengaturanToko()
    ): Result<Unit> {
        val route = planAutoCheckoutPrintRoute(pengaturan)
        if (!route.hasAnyJob) {
            return Result.success(Unit)
        }
        val pairedResult = getPairedPrinters(context)
        if (pairedResult.isFailure) {
            return Result.failure(pairedResult.exceptionOrNull() ?: IllegalStateException("Gagal mengakses Bluetooth."))
        }
        val paired = pairedResult.getOrNull().orEmpty()

        if (route.combineOnSamePrinter) {
            val targetPrinter = paired.firstOrNull {
                it.address.equals(route.cashierPrinterAddress, ignoreCase = true)
            } ?: return Result.failure(
                IllegalStateException("Printer default tidak ditemukan di daftar ter-pairing.")
            )
            return printAutoCheckoutJobs58mm(
                context = context,
                printer = targetPrinter,
                transaksiWithDetails = transaksiWithDetails,
                pengaturan = pengaturan
            )
        }

        val errors = mutableListOf<String>()
        if (route.printCustomerReceipt) {
            val cashierPrinter = paired.firstOrNull {
                it.address.equals(route.cashierPrinterAddress, ignoreCase = true)
            }
            if (cashierPrinter != null) {
                printReceipt58mm(
                    context = context,
                    printer = cashierPrinter,
                    transaksiWithDetails = transaksiWithDetails,
                    pengaturan = pengaturan,
                    copies = route.customerReceiptCopies
                ).onFailure { err ->
                    errors.add(err.message ?: "Gagal cetak struk di printer kasir.")
                }
            } else {
                errors.add("Printer kasir tidak ditemukan di perangkat ter-pairing.")
            }
        }

        if (route.printKitchenTicket) {
            val kitchenPrinter = paired.firstOrNull {
                it.address.equals(route.kitchenPrinterAddress, ignoreCase = true)
            }
            if (kitchenPrinter != null) {
                printKitchenTicket58mm(
                    context = context,
                    printer = kitchenPrinter,
                    transaksiWithDetails = transaksiWithDetails,
                    pengaturan = pengaturan
                ).onFailure { err ->
                    errors.add(err.message ?: "Gagal cetak tiket di printer dapur.")
                }
            } else {
                errors.add("Printer Bar/Dapur tidak ditemukan di perangkat ter-pairing.")
            }
        }

        return if (errors.isEmpty()) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException(errors.joinToString(" ")))
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun printTestPage(
        context: Context,
        printer: PairedPrinterDevice,
        pengaturan: PengaturanToko = PengaturanToko()
    ): Result<Unit> = sendRawBytes(
        context = context,
        printer = printer,
        payload = buildTestPagePayload(pengaturan)
    )

    @SuppressLint("MissingPermission")
    suspend fun printKitchenTestPage(
        context: Context,
        printer: PairedPrinterDevice,
        pengaturan: PengaturanToko = PengaturanToko()
    ): Result<Unit> = sendRawBytes(
        context = context,
        printer = printer,
        payload = buildKitchenTestPagePayload(pengaturan)
    )

    @SuppressLint("MissingPermission")
    private suspend fun sendRawBytes(
        context: Context,
        printer: PairedPrinterDevice,
        payload: ByteArray
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!hasBluetoothPermission(context)) {
            return@withContext Result.failure(SecurityException("Izin Bluetooth belum diberikan."))
        }
        var socket: BluetoothSocket? = null
        try {
            val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            bluetoothManager?.adapter?.cancelDiscovery()

            socket = printer.device.createRfcommSocketToServiceRecord(SPP_UUID)
            socket.connect()

            socket.outputStream.use { out ->
                out.write(payload)
                out.flush()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Gagal mencetak ke ${printer.name}: ${e.localizedMessage ?: "Koneksi gagal"}"))
        } finally {
            try {
                socket?.close()
            } catch (_: Exception) {
            }
        }
    }

    fun stripAddOnPrices(addOnsSummary: String): String {
        if (addOnsSummary.isBlank()) return ""
        return addOnPriceSuffixRegex
            .replace(addOnsSummary, "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString(", ")
    }

    fun buildMultiCopyPayload(singleCopy: ByteArray, copies: Int): ByteArray {
        val safeCopies = copies.coerceIn(1, 5)
        if (safeCopies == 1) return singleCopy
        val out = ByteArrayOutputStream(singleCopy.size * safeCopies)
        repeat(safeCopies) {
            out.write(singleCopy)
        }
        return out.toByteArray()
    }

    fun buildKitchenTicketData(twd: TransaksiWithDetails): KitchenTicketData {
        val t = twd.transaksi
        return KitchenTicketData(
            orderNumber = t.nomorStruk,
            timestampMillis = t.waktuTransaksi,
            namaKasir = t.namaKasir.ifBlank { "Pemilik" },
            tipePesanan = t.tipePesanan.ifBlank { "Dine-In" },
            nomorMeja = t.nomorMeja.trim(),
            namaPelanggan = t.namaPelanggan.trim(),
            statusLabel = if (t.isVoid) "VOID / DIBATALKAN" else "LUNAS / DIPROSES",
            isVoid = t.isVoid,
            items = twd.details.map { detail ->
                KitchenTicketItem(
                    namaMenu = detail.namaMenu,
                    qty = detail.qty.coerceAtLeast(1),
                    addOnsSummary = stripAddOnPrices(detail.addOnsSummary),
                    catatan = detail.catatan.trim()
                )
            }
        )
    }

    fun buildKitchenTicketData(
        holdOrder: HoldOrder,
        pengaturan: PengaturanToko = PengaturanToko()
    ): KitchenTicketData {
        val drafts = HoldOrderItemDraft.fromJson(holdOrder.itemsJson)
        val orderNum = HoldOrderItemDraft.resolveDisplayOrderNumber(holdOrder)
        val kasirName = pengaturan.activeKaryawanNama.trim()
            .ifBlank { pengaturan.resolvedNamaPemilik() }
        return KitchenTicketData(
            orderNumber = orderNum,
            timestampMillis = holdOrder.waktuHold,
            namaKasir = kasirName,
            tipePesanan = holdOrder.tipePesanan.ifBlank { "Dine-In" },
            nomorMeja = holdOrder.nomorMeja.trim(),
            namaPelanggan = holdOrder.namaPelangganAtauMeja.trim(),
            statusLabel = "OPEN BILL / HOLD",
            isVoid = false,
            items = drafts.map { draft ->
                KitchenTicketItem(
                    namaMenu = draft.namaMenu.ifBlank { "Item" },
                    qty = draft.qty.coerceAtLeast(1),
                    addOnsSummary = stripAddOnPrices(draft.addOnsSummary),
                    catatan = draft.catatan.trim()
                )
            }
        )
    }

    fun buildKitchenTicket58mmPayload(
        twd: TransaksiWithDetails,
        pengaturan: PengaturanToko = PengaturanToko()
    ): ByteArray = buildKitchenTicket58mmPayload(buildKitchenTicketData(twd), pengaturan)

    fun buildKitchenTicket58mmPayload(
        holdOrder: HoldOrder,
        pengaturan: PengaturanToko = PengaturanToko()
    ): ByteArray = buildKitchenTicket58mmPayload(buildKitchenTicketData(holdOrder, pengaturan), pengaturan)

    fun buildKitchenTicket58mmPayload(
        ticket: KitchenTicketData,
        pengaturan: PengaturanToko = PengaturanToko()
    ): ByteArray {
        val out = ByteArrayOutputStream()
        val storeName = pengaturan.namaToko.ifBlank { "Qilo" }

        // ESC @ (Initialize printer)
        out.write(byteArrayOf(0x1B, 0x40))
        // Header: TIKET DAPUR / BARISTA
        out.write(byteArrayOf(0x1B, 0x61, 0x01))
        out.write(byteArrayOf(0x1B, 0x45, 0x01))
        out.write(byteArrayOf(0x1D, 0x21, 0x01))
        out.write("TIKET DAPUR / BARISTA\n".toByteArray(Charsets.UTF_8))

        out.write(byteArrayOf(0x1D, 0x21, 0x00))
        out.write(byteArrayOf(0x1B, 0x45, 0x00))
        out.write("$storeName\n".toByteArray(Charsets.UTF_8))
        if (ticket.isVoid) {
            out.write(byteArrayOf(0x1B, 0x45, 0x01))
            out.write("*** TRANSAKSI VOID ***\n".toByteArray(Charsets.UTF_8))
            out.write(byteArrayOf(0x1B, 0x45, 0x00))
        } else if (ticket.statusLabel.isNotBlank()) {
            out.write("[ ${ticket.statusLabel} ]\n".toByteArray(Charsets.UTF_8))
        }
        out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))

        // Left align order metadata
        out.write(byteArrayOf(0x1B, 0x61, 0x00))
        if (ticket.nomorMeja.isNotBlank()) {
            out.write(byteArrayOf(0x1B, 0x45, 0x01))
            out.write(byteArrayOf(0x1D, 0x21, 0x01))
            out.write("MEJA   : ${ticket.nomorMeja}\n".toByteArray(Charsets.UTF_8))
            out.write(byteArrayOf(0x1D, 0x21, 0x00))
            out.write(byteArrayOf(0x1B, 0x45, 0x00))
        }
        out.write("Tipe   : ${ticket.tipePesanan.ifBlank { "Dine-In" }}\n".toByteArray(Charsets.UTF_8))
        out.write("Order  : ${ticket.orderNumber}\n".toByteArray(Charsets.UTF_8))
        if (ticket.namaPelanggan.isNotBlank()) {
            out.write("Pemesan: ${ticket.namaPelanggan}\n".toByteArray(Charsets.UTF_8))
        }
        out.write("Waktu  : ${CurrencyFormatter.formatDateTime(ticket.timestampMillis)}\n".toByteArray(Charsets.UTF_8))
        out.write("Kasir  : ${ticket.namaKasir.ifBlank { "Pemilik" }}\n".toByteArray(Charsets.UTF_8))
        out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))

        // Kitchen / Barista items strictly without prices
        ticket.items.forEach { item ->
            out.write(byteArrayOf(0x1B, 0x45, 0x01))
            out.write("${item.qty}x ${item.namaMenu}\n".toByteArray(Charsets.UTF_8))
            out.write(byteArrayOf(0x1B, 0x45, 0x00))
            if (item.addOnsSummary.isNotBlank()) {
                out.write("   + ${item.addOnsSummary}\n".toByteArray(Charsets.UTF_8))
            }
            if (item.catatan.isNotBlank()) {
                out.write("   * Catatan: ${item.catatan}\n".toByteArray(Charsets.UTF_8))
            }
        }

        out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))
        val totalQty = ticket.items.sumOf { it.qty }
        out.write(byteArrayOf(0x1B, 0x45, 0x01))
        out.write("Total Item: $totalQty item\n".toByteArray(Charsets.UTF_8))
        out.write(byteArrayOf(0x1B, 0x45, 0x00))
        out.write("\n\n\n".toByteArray(Charsets.UTF_8))
        out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
        return out.toByteArray()
    }

    fun buildZReportData(
        shift: ShiftKasir,
        useModalAwal: Boolean = true
    ): ZReportData {
        val closeTime = if (shift.waktuTutup > 0L) shift.waktuTutup else System.currentTimeMillis()
        return ZReportData(
            shiftId = shift.id,
            namaKasir = shift.namaKasir.ifBlank { "Pemilik" },
            waktuBuka = shift.waktuBuka,
            waktuTutup = closeTime,
            modalAwal = shift.modalAwal,
            penjualanTunai = shift.totalPenjualanTunai,
            penjualanQris = shift.totalPenjualanQris,
            kasKecilCash = shift.totalKasKecilCash,
            uangDiharapkan = shift.uangDiharapkan,
            uangFisikAktual = shift.uangFisikAkhir,
            selisih = shift.selisih,
            jumlahTransaksi = shift.jumlahTransaksi,
            catatanBuka = shift.catatanBuka.trim(),
            catatanTutup = shift.catatanTutup.trim(),
            useModalAwal = useModalAwal
        )
    }

    fun buildZReport58mmPayload(
        shift: ShiftKasir,
        pengaturan: PengaturanToko = PengaturanToko()
    ): ByteArray = buildZReport58mmPayload(
        report = buildZReportData(shift, pengaturan.shiftUseModalAwal),
        pengaturan = pengaturan
    )

    fun buildZReport58mmPayload(
        report: ZReportData,
        pengaturan: PengaturanToko = PengaturanToko()
    ): ByteArray {
        val out = ByteArrayOutputStream()
        val storeName = pengaturan.namaToko.ifBlank { "Qilo" }

        // ESC @ (Initialize printer)
        out.write(byteArrayOf(0x1B, 0x40))
        // Header: Z-REPORT TUTUP SHIFT
        out.write(byteArrayOf(0x1B, 0x61, 0x01))
        out.write(byteArrayOf(0x1B, 0x45, 0x01))
        out.write(byteArrayOf(0x1D, 0x21, 0x01))
        out.write("Z-REPORT TUTUP SHIFT\n".toByteArray(Charsets.UTF_8))

        out.write(byteArrayOf(0x1D, 0x21, 0x00))
        out.write(byteArrayOf(0x1B, 0x45, 0x00))
        out.write("$storeName\n".toByteArray(Charsets.UTF_8))
        if (pengaturan.alamatDanTelepon.isNotBlank()) {
            out.write("${pengaturan.alamatDanTelepon}\n".toByteArray(Charsets.UTF_8))
        }
        if (pengaturan.nomorHp.isNotBlank()) {
            out.write("${pengaturan.nomorHp}\n".toByteArray(Charsets.UTF_8))
        }
        out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))

        // Left-aligned shift metadata
        out.write(byteArrayOf(0x1B, 0x61, 0x00))
        out.write("Kasir  : ${report.namaKasir.ifBlank { "Pemilik" }}\n".toByteArray(Charsets.UTF_8))
        out.write("Buka   : ${CurrencyFormatter.formatDateTime(report.waktuBuka)}\n".toByteArray(Charsets.UTF_8))
        out.write("Tutup  : ${CurrencyFormatter.formatDateTime(report.waktuTutup)}\n".toByteArray(Charsets.UTF_8))
        out.write("Trx    : ${report.jumlahTransaksi} transaksi\n".toByteArray(Charsets.UTF_8))
        out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))

        // Omzet & Kas Ringkasan
        out.write("${formatColumns("Kas Awal", CurrencyFormatter.formatRupiah(report.modalAwal))}\n".toByteArray(Charsets.UTF_8))
        out.write("${formatColumns("Omzet Tunai", "+${CurrencyFormatter.formatRupiah(report.penjualanTunai)}")}\n".toByteArray(Charsets.UTF_8))
        out.write("${formatColumns("Omzet QRIS", CurrencyFormatter.formatRupiah(report.penjualanQris))}\n".toByteArray(Charsets.UTF_8))
        out.write(byteArrayOf(0x1B, 0x45, 0x01))
        out.write("${formatColumns("TOTAL OMZET", CurrencyFormatter.formatRupiah(report.totalOmzet))}\n".toByteArray(Charsets.UTF_8))
        out.write(byteArrayOf(0x1B, 0x45, 0x00))
        out.write("${formatColumns("Pengeluaran", "-${CurrencyFormatter.formatRupiah(report.kasKecilCash)}")}\n".toByteArray(Charsets.UTF_8))
        out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))

        // Rekonsiliasi Laci
        out.write("${formatColumns("Kas Diharapkan", CurrencyFormatter.formatRupiah(report.uangDiharapkan))}\n".toByteArray(Charsets.UTF_8))
        out.write("${formatColumns("Kas Fisik", CurrencyFormatter.formatRupiah(report.uangFisikAktual))}\n".toByteArray(Charsets.UTF_8))
        val selisihStatus = when {
            report.selisih == 0L -> "Klop"
            report.selisih > 0L -> "Lebih"
            else -> "Kurang"
        }
        val selisihValue = when {
            report.selisih == 0L -> "Rp 0"
            report.selisih > 0L -> "+${CurrencyFormatter.formatRupiah(report.selisih)}"
            else -> "-${CurrencyFormatter.formatRupiah(-report.selisih)}"
        }
        out.write(byteArrayOf(0x1B, 0x45, 0x01))
        out.write("${formatColumns("SELISIH ($selisihStatus)", selisihValue)}\n".toByteArray(Charsets.UTF_8))
        out.write(byteArrayOf(0x1B, 0x45, 0x00))

        if (report.catatanBuka.isNotBlank() || report.catatanTutup.isNotBlank()) {
            out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))
            if (report.catatanBuka.isNotBlank()) {
                out.write("Cat. Buka : ${report.catatanBuka}\n".toByteArray(Charsets.UTF_8))
            }
            if (report.catatanTutup.isNotBlank()) {
                out.write("Cat. Tutup: ${report.catatanTutup}\n".toByteArray(Charsets.UTF_8))
            }
        }

        out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))
        out.write(byteArrayOf(0x1B, 0x61, 0x01))
        out.write("Dicetak: ${CurrencyFormatter.formatDateTime(System.currentTimeMillis())}\n\n\n\n".toByteArray(Charsets.UTF_8))
        out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
        return out.toByteArray()
    }

    fun buildTestPagePayload(pengaturan: PengaturanToko): ByteArray {
        val out = ByteArrayOutputStream()
        val storeName = pengaturan.namaToko.ifBlank { "Qilo" }
        out.write(byteArrayOf(0x1B, 0x40))
        out.write(byteArrayOf(0x1B, 0x61, 0x01))
        out.write(byteArrayOf(0x1B, 0x45, 0x01))
        out.write(byteArrayOf(0x1D, 0x21, 0x01))
        out.write("$storeName\n".toByteArray(Charsets.UTF_8))

        out.write(byteArrayOf(0x1D, 0x21, 0x00))
        out.write(byteArrayOf(0x1B, 0x45, 0x00))
        if (pengaturan.headerTambahan.isNotBlank()) {
            out.write("${pengaturan.headerTambahan}\n".toByteArray(Charsets.UTF_8))
        }
        if (pengaturan.alamatDanTelepon.isNotBlank()) {
            out.write("${pengaturan.alamatDanTelepon}\n".toByteArray(Charsets.UTF_8))
        }
        if (pengaturan.nomorHp.isNotBlank()) {
            out.write("${pengaturan.nomorHp}\n".toByteArray(Charsets.UTF_8))
        }
        out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))
        out.write("TEST PRINT BERHASIL\n".toByteArray(Charsets.UTF_8))
        out.write("Printer Thermal 58mm Siap\n".toByteArray(Charsets.UTF_8))
        out.write("${CurrencyFormatter.formatDateTime(System.currentTimeMillis())}\n".toByteArray(Charsets.UTF_8))
        out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))
        if (pengaturan.footerStruk.isNotBlank()) {
            out.write("${pengaturan.footerStruk}\n".toByteArray(Charsets.UTF_8))
        }
        out.write("\n\n\n".toByteArray(Charsets.UTF_8))
        out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
        return out.toByteArray()
    }

    fun buildKitchenTestPagePayload(pengaturan: PengaturanToko): ByteArray {
        val out = ByteArrayOutputStream()
        val storeName = pengaturan.namaToko.ifBlank { "Qilo" }
        out.write(byteArrayOf(0x1B, 0x40))
        out.write(byteArrayOf(0x1B, 0x61, 0x01))
        out.write(byteArrayOf(0x1B, 0x45, 0x01))
        out.write(byteArrayOf(0x1D, 0x21, 0x01))
        out.write("PRINTER BAR / DAPUR\n".toByteArray(Charsets.UTF_8))

        out.write(byteArrayOf(0x1D, 0x21, 0x00))
        out.write(byteArrayOf(0x1B, 0x45, 0x00))
        out.write("$storeName\n".toByteArray(Charsets.UTF_8))
        out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))
        out.write("TEST PRINT TIKET DAPUR\n".toByteArray(Charsets.UTF_8))
        out.write("Printer Bar/Dapur 58mm Siap\n".toByteArray(Charsets.UTF_8))
        out.write("${CurrencyFormatter.formatDateTime(System.currentTimeMillis())}\n".toByteArray(Charsets.UTF_8))
        out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))
        out.write("\n\n\n".toByteArray(Charsets.UTF_8))
        out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
        return out.toByteArray()
    }

    fun buildEscPos58mmPayload(
        twd: TransaksiWithDetails,
        pengaturan: PengaturanToko = PengaturanToko()
    ): ByteArray {
        val out = ByteArrayOutputStream()
        val t = twd.transaksi
        val storeName = pengaturan.namaToko.ifBlank { "Qilo" }

        // ESC @ (Initialize printer)
        out.write(byteArrayOf(0x1B, 0x40))
        // Align center + Bold + Double Height for Shop Header
        out.write(byteArrayOf(0x1B, 0x61, 0x01))
        out.write(byteArrayOf(0x1B, 0x45, 0x01))
        out.write(byteArrayOf(0x1D, 0x21, 0x01))
        out.write("$storeName\n".toByteArray(Charsets.UTF_8))

        // Normal size & bold off
        out.write(byteArrayOf(0x1D, 0x21, 0x00))
        out.write(byteArrayOf(0x1B, 0x45, 0x00))
        if (pengaturan.headerTambahan.isNotBlank()) {
            out.write("${pengaturan.headerTambahan}\n".toByteArray(Charsets.UTF_8))
        }
        if (pengaturan.alamatDanTelepon.isNotBlank()) {
            out.write("${pengaturan.alamatDanTelepon}\n".toByteArray(Charsets.UTF_8))
        }
        if (pengaturan.nomorHp.isNotBlank()) {
            out.write("${pengaturan.nomorHp}\n".toByteArray(Charsets.UTF_8))
        }
        out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))

        // Align left
        out.write(byteArrayOf(0x1B, 0x61, 0x00))
        if (t.isVoid) {
            out.write("*** TRANSAKSI VOID ***\n".toByteArray(Charsets.UTF_8))
            if (t.alasanVoid.isNotBlank()) {
                out.write("Alasan : ${t.alasanVoid}\n".toByteArray(Charsets.UTF_8))
            }
        }
        out.write("Struk  : ${t.nomorStruk}\n".toByteArray(Charsets.UTF_8))
        out.write("Waktu  : ${CurrencyFormatter.formatDateTime(t.waktuTransaksi)}\n".toByteArray(Charsets.UTF_8))
        out.write("Kasir  : ${t.namaKasir.ifBlank { "Pemilik" }}\n".toByteArray(Charsets.UTF_8))
        val tipeStr = if (t.tipePesanan == "Dine-In" && t.nomorMeja.isNotBlank()) {
            "${t.tipePesanan} (Meja ${t.nomorMeja})"
        } else {
            t.tipePesanan.ifBlank { "Dine-In" }
        }
        out.write("Tipe   : $tipeStr\n".toByteArray(Charsets.UTF_8))
        if (t.namaPelanggan.isNotBlank()) {
            out.write("Pemesan: ${t.namaPelanggan}\n".toByteArray(Charsets.UTF_8))
        }
        out.write("Bayar  : ${t.metodePembayaran}\n".toByteArray(Charsets.UTF_8))
        out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))

        // Items
        twd.details.forEach { d ->
            out.write("${d.namaMenu}\n".toByteArray(Charsets.UTF_8))
            if (d.addOnsSummary.isNotBlank()) {
                out.write("  + ${d.addOnsSummary}\n".toByteArray(Charsets.UTF_8))
            }
            if (d.catatan.isNotBlank()) {
                out.write("  Catatan: ${d.catatan}\n".toByteArray(Charsets.UTF_8))
            }
            val unitPrice = d.hargaSatuanMenu + d.hargaTambahanAddOn
            val left = "${d.qty} x ${CurrencyFormatter.formatRupiah(unitPrice)}"
            val right = CurrencyFormatter.formatRupiah(d.subtotalItem)
            out.write("${formatColumns(left, right)}\n".toByteArray(Charsets.UTF_8))
        }

        out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))
        out.write("${formatColumns("Subtotal", CurrencyFormatter.formatRupiah(t.subtotal))}\n".toByteArray(Charsets.UTF_8))
        if (t.diskonRupiah > 0L) {
            val diskonLabel = if (t.tipeDiskon.equals("PERSEN", ignoreCase = true) && t.nilaiDiskon > 0L) {
                "Diskon (${t.nilaiDiskon}%)"
            } else {
                "Diskon"
            }
            out.write("${formatColumns(diskonLabel, "-${CurrencyFormatter.formatRupiah(t.diskonRupiah)}")}\n".toByteArray(Charsets.UTF_8))
            if (t.keteranganDiskon.isNotBlank()) {
                out.write("  Ket: ${t.keteranganDiskon}\n".toByteArray(Charsets.UTF_8))
            }
        }
        if (t.serviceChargeRupiah > 0L) {
            out.write("${formatColumns("Service", CurrencyFormatter.formatRupiah(t.serviceChargeRupiah))}\n".toByteArray(Charsets.UTF_8))
        }
        if (t.pajakRupiah > 0L) {
            out.write("${formatColumns("Pajak", CurrencyFormatter.formatRupiah(t.pajakRupiah))}\n".toByteArray(Charsets.UTF_8))
        }
        if (t.pembulatanRupiah != 0L) {
            out.write("${formatColumns("Pembulatan", CashRoundingHelper.formatSignedRupiah(t.pembulatanRupiah))}\n".toByteArray(Charsets.UTF_8))
        }
        out.write(byteArrayOf(0x1B, 0x45, 0x01))
        out.write("${formatColumns("TOTAL", CurrencyFormatter.formatRupiah(t.totalBayar))}\n".toByteArray(Charsets.UTF_8))
        out.write(byteArrayOf(0x1B, 0x45, 0x00))

        if (t.nominalTunai > 0L && t.nominalQris > 0L) {
            out.write("${formatColumns("Bayar Tunai", CurrencyFormatter.formatRupiah(t.nominalTunai))}\n".toByteArray(Charsets.UTF_8))
            out.write("${formatColumns("Bayar QRIS", CurrencyFormatter.formatRupiah(t.nominalQris))}\n".toByteArray(Charsets.UTF_8))
        } else {
            out.write("${formatColumns(t.metodePembayaran, CurrencyFormatter.formatRupiah(t.uangDiterima))}\n".toByteArray(Charsets.UTF_8))
            if (t.metodePembayaran == "Tunai") {
                out.write("${formatColumns("Kembalian", CurrencyFormatter.formatRupiah(t.kembalian))}\n".toByteArray(Charsets.UTF_8))
            }
        }
        out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))

        // Center footer
        out.write(byteArrayOf(0x1B, 0x61, 0x01))
        val footer = pengaturan.footerStruk.ifBlank { "Terima kasih atas kunjungan Anda!" }
        out.write("$footer\n\n\n\n".toByteArray(Charsets.UTF_8))

        // Partial cut command (ignored safely if printer has no auto-cutter)
        out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
        return out.toByteArray()
    }

    private fun formatColumns(left: String, right: String): String {
        val spaces = (PAPER_WIDTH_CHARS - left.length - right.length).coerceAtLeast(1)
        return left + " ".repeat(spaces) + right
    }
}
