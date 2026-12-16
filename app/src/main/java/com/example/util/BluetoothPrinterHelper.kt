package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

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
    private const val PAPER_WIDTH_DOTS = 384
    private const val LOGO_MAX_WIDTH_DOTS = 192
    private const val LOGO_MAX_HEIGHT_DOTS = 128
    private const val RASTER_BAND_HEIGHT_DOTS = 24
    private const val SPP_CHUNK_SIZE = 256
    private const val SPP_CHUNK_DELAY_MS = 25L
    private const val SPP_DRAIN_DELAY_MS = 200L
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

    class PrinterNotConfiguredException(message: String) : IllegalStateException(message)

    fun preferredPrinterAddressFor(
        target: ThermalPrintTarget,
        pengaturan: PengaturanToko
    ): String = when (target) {
        ThermalPrintTarget.CUSTOMER_RECEIPT -> resolveCashierPrinterAddress(pengaturan)
        ThermalPrintTarget.KITCHEN_TICKET -> resolveKitchenPrinterAddress(pengaturan)
    }

    fun shouldShowPrinterPicker(
        target: ThermalPrintTarget,
        pengaturan: PengaturanToko,
        isZReport: Boolean = false
    ): Boolean {
        val address = if (isZReport) {
            resolveCashierPrinterAddress(pengaturan)
        } else {
            preferredPrinterAddressFor(target, pengaturan)
        }
        return address.isBlank()
    }

    @SuppressLint("MissingPermission")
    suspend fun printConfiguredTarget58mm(
        context: Context,
        target: ThermalPrintTarget,
        pengaturan: PengaturanToko,
        transaksiWithDetails: TransaksiWithDetails? = null,
        holdOrder: HoldOrder? = null,
        zReport: ZReportData? = null,
        copies: Int = pengaturan.jumlahSalinanStruk.coerceIn(1, 5)
    ): Result<PairedPrinterDevice> {
        val isZReportOnly = zReport != null && transaksiWithDetails == null && holdOrder == null
        val targetAddress = if (isZReportOnly) {
            resolveCashierPrinterAddress(pengaturan)
        } else {
            preferredPrinterAddressFor(target, pengaturan)
        }
        if (targetAddress.isBlank()) {
            return Result.failure(
                PrinterNotConfiguredException("Printer belum diatur di menu Pengaturan.")
            )
        }
        val paired = getPairedPrinters(context).getOrElse { err ->
            return Result.failure(err)
        }
        val printer = paired.firstOrNull {
            it.address.equals(targetAddress, ignoreCase = true)
        } ?: return Result.failure(
            IllegalStateException("Printer tersimpan ($targetAddress) tidak ditemukan di perangkat ter-pairing.")
        )
        val printRes = when {
            isZReportOnly && zReport != null -> {
                printZReport58mm(
                    context = context,
                    printer = printer,
                    report = zReport,
                    pengaturan = pengaturan
                )
            }
            holdOrder != null -> {
                printKitchenTicket58mm(
                    context = context,
                    printer = printer,
                    holdOrder = holdOrder,
                    pengaturan = pengaturan
                )
            }
            transaksiWithDetails != null && target == ThermalPrintTarget.KITCHEN_TICKET -> {
                printKitchenTicket58mm(
                    context = context,
                    printer = printer,
                    transaksiWithDetails = transaksiWithDetails,
                    pengaturan = pengaturan
                )
            }
            transaksiWithDetails != null -> {
                printReceipt58mm(
                    context = context,
                    printer = printer,
                    transaksiWithDetails = transaksiWithDetails,
                    pengaturan = pengaturan,
                    copies = copies
                )
            }
            else -> Result.failure(IllegalStateException("Data cetak tidak tersedia."))
        }
        return printRes.map { printer }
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
                var offset = 0
                while (offset < payload.size) {
                    val len = minOf(SPP_CHUNK_SIZE, payload.size - offset)
                    out.write(payload, offset, len)
                    out.flush()
                    offset += len
                    if (offset < payload.size) {
                        Thread.sleep(SPP_CHUNK_DELAY_MS)
                    }
                }
                Thread.sleep(SPP_DRAIN_DELAY_MS)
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
        writeLogoIfEnabled(out, pengaturan)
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
        // Align center + Logo (if enabled) + Bold + Double Height for Shop Header
        out.write(byteArrayOf(0x1B, 0x61, 0x01))
        writeLogoIfEnabled(out, pengaturan)
        out.write(byteArrayOf(0x1B, 0x45, 0x01))
        out.write(byteArrayOf(0x1D, 0x21, 0x01))
        wrapParagraphs(storeName).forEach { line ->
            out.write("$line\n".toByteArray(Charsets.UTF_8))
        }

        // Normal size & bold off for subtitle, address, phone
        out.write(byteArrayOf(0x1D, 0x21, 0x00))
        out.write(byteArrayOf(0x1B, 0x45, 0x00))
        if (pengaturan.headerTambahan.isNotBlank()) {
            wrapParagraphs(pengaturan.headerTambahan).forEach { line ->
                out.write("$line\n".toByteArray(Charsets.UTF_8))
            }
        }
        if (pengaturan.alamatDanTelepon.isNotBlank()) {
            wrapParagraphs(pengaturan.alamatDanTelepon).forEach { line ->
                out.write("$line\n".toByteArray(Charsets.UTF_8))
            }
        }
        if (pengaturan.nomorHp.isNotBlank()) {
            wrapParagraphs(pengaturan.nomorHp).forEach { line ->
                out.write("$line\n".toByteArray(Charsets.UTF_8))
            }
        }
        // Centered bold nomorStruk right below store info (matching ReceiptPreviewCard)
        out.write(byteArrayOf(0x1B, 0x45, 0x01))
        out.write("${t.nomorStruk}\n".toByteArray(Charsets.UTF_8))
        out.write(byteArrayOf(0x1B, 0x45, 0x00))

        if (t.isVoid) {
            out.write(byteArrayOf(0x1B, 0x45, 0x01))
            out.write("*** TRANSAKSI VOID ***\n".toByteArray(Charsets.UTF_8))
            out.write(byteArrayOf(0x1B, 0x45, 0x00))
            if (t.alasanVoid.isNotBlank()) {
                val by = t.voidOleh.ifBlank { "Pemilik" }
                wrapParagraphs("Oleh $by - Alasan: ${t.alasanVoid}").forEach { line ->
                    out.write("$line\n".toByteArray(Charsets.UTF_8))
                }
            }
        }
        out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))

        // Align left for metadata matching ReceiptPreviewCard (Kasir, Waktu, Pesanan, Pelanggan)
        out.write(byteArrayOf(0x1B, 0x61, 0x00))
        val kasirName = t.namaKasir.ifBlank { "Pemilik" }
        wrapKeyValuePrefix("Kasir  : ", kasirName).forEach { line ->
            out.write("$line\n".toByteArray(Charsets.UTF_8))
        }
        wrapKeyValuePrefix(
            "Waktu  : ",
            CurrencyFormatter.formatDateTime(t.waktuTransaksi)
        ).forEach { line ->
            out.write("$line\n".toByteArray(Charsets.UTF_8))
        }
        val tipeStr = if (t.tipePesanan == "Dine-In" && t.nomorMeja.isNotBlank()) {
            "${t.tipePesanan} (Meja ${t.nomorMeja})"
        } else {
            t.tipePesanan.ifBlank { "Dine-In" }
        }
        val pesananLine = listOfNotNull(
            tipeStr.takeIf { it.isNotBlank() },
            t.metodePembayaran.takeIf { it.isNotBlank() }
        ).joinToString(" - ")
        wrapKeyValuePrefix("Pesanan: ", pesananLine).forEach { line ->
            out.write("$line\n".toByteArray(Charsets.UTF_8))
        }
        if (t.namaPelanggan.isNotBlank()) {
            wrapKeyValuePrefix("Pelanggan: ", t.namaPelanggan).forEach { line ->
                out.write("$line\n".toByteArray(Charsets.UTF_8))
            }
        }
        out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))

        // Items matching ReceiptPreviewCard: bold "Qtyx NamaMenu" + right subtotal, add-ons, notes, "  @ Rp unit"
        twd.details.forEach { d ->
            val unitPrice = d.hargaSatuanMenu + d.hargaTambahanAddOn
            val right = CurrencyFormatter.formatRupiah(d.subtotalItem)
            out.write(byteArrayOf(0x1B, 0x45, 0x01))
            writeColumnsWithWrap(
                out = out,
                leftText = "${d.qty}x ${d.namaMenu}",
                rightText = right,
                continuationIndent = "   "
            )
            out.write(byteArrayOf(0x1B, 0x45, 0x00))

            if (d.addOnsSummary.isNotBlank()) {
                wrapKeyValuePrefix("  + ", d.addOnsSummary).forEach { line ->
                    out.write("$line\n".toByteArray(Charsets.UTF_8))
                }
            }
            if (d.catatan.isNotBlank()) {
                wrapKeyValuePrefix("  Catatan: ", d.catatan).forEach { line ->
                    out.write("$line\n".toByteArray(Charsets.UTF_8))
                }
            }
            out.write("  @ ${CurrencyFormatter.formatRupiah(unitPrice)}\n".toByteArray(Charsets.UTF_8))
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
                wrapKeyValuePrefix("  Ket: ", t.keteranganDiskon).forEach { line ->
                    out.write("$line\n".toByteArray(Charsets.UTF_8))
                }
            }
        }
        if (t.serviceChargeRupiah > 0L) {
            val svcLabel = if (t.serviceChargePersen > 0.0) {
                "Service (${formatPct(t.serviceChargePersen)}%)"
            } else {
                "Service"
            }
            out.write("${formatColumns(svcLabel, CurrencyFormatter.formatRupiah(t.serviceChargeRupiah))}\n".toByteArray(Charsets.UTF_8))
        }
        if (t.pajakRupiah > 0L) {
            val taxLabel = if (t.pajakPersen > 0.0) {
                "Pajak (${formatPct(t.pajakPersen)}%)"
            } else {
                "Pajak"
            }
            out.write("${formatColumns(taxLabel, CurrencyFormatter.formatRupiah(t.pajakRupiah))}\n".toByteArray(Charsets.UTF_8))
        }
        if (t.pembulatanRupiah != 0L) {
            out.write("${formatColumns("Pembulatan Tunai", CashRoundingHelper.formatSignedRupiah(t.pembulatanRupiah))}\n".toByteArray(Charsets.UTF_8))
        }
        out.write(byteArrayOf(0x1B, 0x45, 0x01))
        val totalLabel = if (t.isVoid) "TOTAL (VOID)" else "TOTAL BAYAR"
        out.write("${formatColumns(totalLabel, CurrencyFormatter.formatRupiah(t.totalBayar))}\n".toByteArray(Charsets.UTF_8))
        out.write(byteArrayOf(0x1B, 0x45, 0x00))

        if (t.nominalTunai > 0L && t.nominalQris > 0L) {
            out.write("${formatColumns("Bayar Tunai", CurrencyFormatter.formatRupiah(t.nominalTunai))}\n".toByteArray(Charsets.UTF_8))
            out.write("${formatColumns("Bayar QRIS", CurrencyFormatter.formatRupiah(t.nominalQris))}\n".toByteArray(Charsets.UTF_8))
        } else {
            out.write("${formatColumns("Diterima (${t.metodePembayaran})", CurrencyFormatter.formatRupiah(t.uangDiterima))}\n".toByteArray(Charsets.UTF_8))
            if (t.metodePembayaran == "Tunai") {
                out.write("${formatColumns("Kembalian", CurrencyFormatter.formatRupiah(t.kembalian))}\n".toByteArray(Charsets.UTF_8))
            }
        }

        if (pengaturan.footerStruk.isNotBlank()) {
            out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))
            out.write(byteArrayOf(0x1B, 0x61, 0x01))
            wrapParagraphs(pengaturan.footerStruk).forEach { line ->
                out.write("$line\n".toByteArray(Charsets.UTF_8))
            }
        } else {
            out.write(("${"-".repeat(PAPER_WIDTH_CHARS)}\n").toByteArray(Charsets.UTF_8))
        }

        out.write("\n\n\n".toByteArray(Charsets.UTF_8))
        // Partial cut command (ignored safely if printer has no auto-cutter)
        out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
        return out.toByteArray()
    }

    private fun writeColumnsWithWrap(
        out: ByteArrayOutputStream,
        leftText: String,
        rightText: String,
        continuationIndent: String = "   "
    ) {
        if (leftText.length + 1 + rightText.length <= PAPER_WIDTH_CHARS) {
            out.write("${formatColumns(leftText, rightText)}\n".toByteArray(Charsets.UTF_8))
            return
        }
        val maxLastLineWidth = (PAPER_WIDTH_CHARS - rightText.length - 1).coerceAtLeast(12)
        val lines = wrapLines(leftText, maxWidth = maxLastLineWidth, continuationIndent = continuationIndent)
        if (lines.isEmpty()) {
            out.write("${formatColumns("", rightText)}\n".toByteArray(Charsets.UTF_8))
            return
        }
        for (i in 0 until lines.lastIndex) {
            out.write("${lines[i]}\n".toByteArray(Charsets.UTF_8))
        }
        val lastLine = lines.last()
        if (lastLine.length + 1 + rightText.length <= PAPER_WIDTH_CHARS) {
            out.write("${formatColumns(lastLine, rightText)}\n".toByteArray(Charsets.UTF_8))
        } else {
            out.write("$lastLine\n".toByteArray(Charsets.UTF_8))
            out.write("${formatColumns("", rightText)}\n".toByteArray(Charsets.UTF_8))
        }
    }

    private fun wrapKeyValuePrefix(
        prefix: String,
        value: String,
        maxWidth: Int = PAPER_WIDTH_CHARS
    ): List<String> {
        val cleanValue = value.trim()
        if (cleanValue.isEmpty()) return listOf(prefix.trimEnd())
        if (prefix.length + cleanValue.length <= maxWidth) {
            return listOf(prefix + cleanValue)
        }
        val indent = " ".repeat(prefix.length)
        val availableWidth = (maxWidth - prefix.length).coerceAtLeast(8)
        val wrapped = wrapLines(cleanValue, maxWidth = availableWidth, continuationIndent = "")
        return wrapped.mapIndexed { index, line ->
            if (index == 0) prefix + line else indent + line
        }
    }

    private fun wrapParagraphs(
        text: String,
        maxWidth: Int = PAPER_WIDTH_CHARS,
        continuationIndent: String = ""
    ): List<String> {
        return text.lines().flatMap { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) emptyList() else wrapLines(trimmed, maxWidth, continuationIndent)
        }
    }

    private fun wrapLines(
        text: String,
        maxWidth: Int = PAPER_WIDTH_CHARS,
        continuationIndent: String = ""
    ): List<String> {
        val leadingSpacesCount = text.indexOfFirst { !it.isWhitespace() }.let { if (it < 0) 0 else it }
        val leadingIndent = text.substring(0, leadingSpacesCount)
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()

        val result = mutableListOf<String>()
        val words = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
        var current = StringBuilder(leadingIndent)
        var isFirstLine = true

        for (word in words) {
            val baseIndent = if (isFirstLine) leadingIndent else continuationIndent
            val needsSpace = current.length > baseIndent.length
            val candidateLength = current.length + (if (needsSpace) 1 else 0) + word.length
            if (needsSpace && candidateLength > maxWidth) {
                result.add(current.toString())
                isFirstLine = false
                current = StringBuilder(continuationIndent)
                appendWordWithSplit(word, maxWidth, continuationIndent, result, current)
            } else if (!needsSpace && current.length + word.length > maxWidth) {
                appendWordWithSplit(word, maxWidth, continuationIndent, result, current)
                isFirstLine = false
            } else {
                if (needsSpace) current.append(' ')
                current.append(word)
            }
        }
        if (current.isNotEmpty()) {
            result.add(current.toString())
        }
        return result
    }

    private fun appendWordWithSplit(
        word: String,
        maxWidth: Int,
        continuationIndent: String,
        result: MutableList<String>,
        current: StringBuilder
    ) {
        var idx = 0
        while (idx < word.length) {
            val remainingSpace = (maxWidth - current.length).coerceAtLeast(1)
            val end = (idx + remainingSpace).coerceAtMost(word.length)
            current.append(word.substring(idx, end))
            if (end < word.length) {
                result.add(current.toString())
                current.clear()
                current.append(continuationIndent)
            }
            idx = end
        }
    }

    private fun formatPct(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString()
        else String.format(java.util.Locale.US, "%.1f", value)
    }

    private fun writeLogoIfEnabled(out: ByteArrayOutputStream, pengaturan: PengaturanToko) {
        if (!pengaturan.tampilkanLogo || pengaturan.logoPath.isBlank()) return
        val logoBytes = buildEscPosLogoRasterBytes(pengaturan.logoPath) ?: return
        out.write(byteArrayOf(0x1B, 0x61, 0x01))
        out.write(logoBytes)
        out.write(byteArrayOf(0x0A))
        out.write(byteArrayOf(0x1B, 0x61, 0x01))
    }

    internal fun buildEscPosLogoRasterBytes(logoPath: String): ByteArray? {
        val decoded = decodeLogoBitmapForThermal(logoPath) ?: return null
        return try {
            encodeBitmapToEscPosRaster58mm(decoded)
        } catch (_: Throwable) {
            null
        } finally {
            if (!decoded.isRecycled) {
                decoded.recycle()
            }
        }
    }

    internal fun encodeBitmapToEscPosRaster58mm(
        source: Bitmap,
        maxLogoWidthDots: Int = LOGO_MAX_WIDTH_DOTS,
        maxLogoHeightDots: Int = LOGO_MAX_HEIGHT_DOTS,
        bandHeightDots: Int = RASTER_BAND_HEIGHT_DOTS
    ): ByteArray {
        val readableSource = if (source.config == Bitmap.Config.HARDWARE) {
            source.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            source
        }
        try {
            val srcW = readableSource.width.coerceAtLeast(1)
            val srcH = readableSource.height.coerceAtLeast(1)
            val srcPixels = IntArray(srcW * srcH)
            readableSource.getPixels(srcPixels, 0, srcW, 0, 0, srcW, srcH)

            val scale = minOf(
                maxLogoWidthDots.toFloat() / srcW.toFloat(),
                maxLogoHeightDots.toFloat() / srcH.toFloat(),
                2.0f
            )
            val targetW = (srcW * scale).roundToInt().coerceIn(1, maxLogoWidthDots)
            val targetH = (srcH * scale).roundToInt().coerceIn(1, maxLogoHeightDots)
            // Keep raster tightly sized to logo width (<= 24 bytes / 192 dots) so
            // 58mm printers with <384 dot printable width or small buffers never drop GS v 0;
            // horizontal centering is handled by ESC a 1.
            val widthBytes = ((targetW + 7) / 8).coerceAtLeast(1)
            val paddedWidthDots = widthBytes * 8
            val xOffset = (paddedWidthDots - targetW) / 2
            val safeBandHeight = bandHeightDots.coerceIn(1, 24)
            val bandCount = (targetH + safeBandHeight - 1) / safeBandHeight
            val out = ByteArrayOutputStream(bandCount * 8 + widthBytes * targetH)

            var bandStartY = 0
            while (bandStartY < targetH) {
                val currentBandH = minOf(safeBandHeight, targetH - bandStartY)
                // GS v 0 m xL xH yL yH (Raster bit image, m=0 normal)
                out.write(
                    byteArrayOf(
                        0x1D,
                        0x76,
                        0x30,
                        0x00,
                        (widthBytes and 0xFF).toByte(),
                        ((widthBytes shr 8) and 0xFF).toByte(),
                        (currentBandH and 0xFF).toByte(),
                        ((currentBandH shr 8) and 0xFF).toByte()
                    )
                )

                for (dy in bandStartY until (bandStartY + currentBandH)) {
                    val syStart = ((dy.toFloat() / targetH.toFloat()) * srcH).toInt().coerceIn(0, srcH - 1)
                    val syEnd = (((dy + 1).toFloat() / targetH.toFloat()) * srcH).toInt().coerceIn(syStart + 1, srcH)
                    for (byteIdx in 0 until widthBytes) {
                        val xStart = byteIdx * 8
                        var slice = 0
                        for (bit in 0 until 8) {
                            val localX = (xStart + bit) - xOffset
                            if (localX in 0 until targetW) {
                                val sxStart = ((localX.toFloat() / targetW.toFloat()) * srcW).toInt().coerceIn(0, srcW - 1)
                                val sxEnd = (((localX + 1).toFloat() / targetW.toFloat()) * srcW).toInt().coerceIn(sxStart + 1, srcW)

                                var sumR = 0.0
                                var sumG = 0.0
                                var sumB = 0.0
                                var count = 0
                                for (sy in syStart until syEnd) {
                                    val rowBase = sy * srcW
                                    for (sx in sxStart until sxEnd) {
                                        val argb = srcPixels[rowBase + sx]
                                        val a = ((argb ushr 24) and 0xFF) / 255.0
                                        val r = (argb ushr 16) and 0xFF
                                        val g = (argb ushr 8) and 0xFF
                                        val b = argb and 0xFF
                                        // Alpha-composite onto white paper
                                        sumR += r * a + 255.0 * (1.0 - a)
                                        sumG += g * a + 255.0 * (1.0 - a)
                                        sumB += b * a + 255.0 * (1.0 - a)
                                        count++
                                    }
                                }
                                if (count > 0) {
                                    val luminance = (0.299 * (sumR / count)) +
                                        (0.587 * (sumG / count)) +
                                        (0.114 * (sumB / count))
                                    if (luminance < 195.0) {
                                        slice = slice or (1 shl (7 - bit))
                                    }
                                }
                            }
                        }
                        out.write(slice)
                    }
                }
                bandStartY += currentBandH
            }
            return out.toByteArray()
        } finally {
            if (readableSource !== source && !readableSource.isRecycled) {
                readableSource.recycle()
            }
        }
    }

    private fun decodeLogoBitmapForThermal(logoPath: String): Bitmap? {
        return try {
            val normalizedPath = logoPath.removePrefix("file://").trim()
            val file = File(normalizedPath)
            if (!file.exists() || file.length() <= 0L) return null
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(normalizedPath, boundsOpts)
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null
            var sampleSize = 1
            while (
                boundsOpts.outWidth / sampleSize > PAPER_WIDTH_DOTS * 2 ||
                boundsOpts.outHeight / sampleSize > LOGO_MAX_HEIGHT_DOTS * 2
            ) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(normalizedPath, decodeOpts)
        } catch (_: Throwable) {
            null
        }
    }

    private fun formatColumns(left: String, right: String): String {
        val spaces = (PAPER_WIDTH_CHARS - left.length - right.length).coerceAtLeast(1)
        return left + " ".repeat(spaces) + right
    }
}
