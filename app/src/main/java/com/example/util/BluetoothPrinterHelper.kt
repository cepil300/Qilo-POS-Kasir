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
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.TransaksiWithDetails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

data class PairedPrinterDevice(
    val name: String,
    val address: String,
    val device: BluetoothDevice
)

/**
 * Helper class untuk koneksi dan pencetakan struk ke Printer Thermal Bluetooth 58mm (ESC/POS).
 */
object BluetoothPrinterHelper {

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private const val PAPER_WIDTH_CHARS = 32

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
        pengaturan: PengaturanToko = PengaturanToko()
    ): Result<Unit> = sendRawBytes(
        context = context,
        printer = printer,
        payload = buildEscPos58mmPayload(transaksiWithDetails, pengaturan)
    )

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
