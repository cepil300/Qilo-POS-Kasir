package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.entity.LogWaste
import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.TransaksiWithDetails
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {

    fun exportAndShareReport(
        context: Context,
        periodLabel: String,
        transaksiList: List<TransaksiWithDetails>,
        pengeluaranList: List<PengeluaranKas>,
        wasteList: List<LogWaste>
    ): Result<File> {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply {
                if (!exists()) mkdirs()
            }
            val fileStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val csvFile = File(exportDir, "Laporan_KopiKasir_$fileStamp.csv")

            val sb = StringBuilder()
            // UTF-8 BOM agar Excel langsung membaca karakter UTF-8 dengan benar
            sb.append('\uFEFF')

            sb.appendLine("LAPORAN KEUANGAN KOPIKASIR - $periodLabel")
            sb.appendLine("Diekspor pada,${escapeCsv(CurrencyFormatter.formatDateTime(System.currentTimeMillis()))}")
            sb.appendLine()

            sb.appendLine("RIWAYAT TRANSAKSI PENJUALAN")
            sb.appendLine("No Struk,Waktu,Pelanggan,Metode Bayar,Item Pesanan,Subtotal,Diskon,Total Penjualan,Total HPP,Laba Kotor Transaksi,Uang Diterima,Kembalian")

            transaksiList.forEach { twd ->
                val t = twd.transaksi
                val itemsText = twd.details.joinToString(" | ") { d ->
                    val addOnText = if (d.addOnsSummary.isNotBlank()) " (${d.addOnsSummary})" else ""
                    "${d.qty}x ${d.namaMenu}$addOnText"
                }
                val laba = t.totalBayar - t.totalHpp
                sb.appendLine(
                    listOf(
                        escapeCsv(t.nomorStruk),
                        escapeCsv(CurrencyFormatter.formatDateTime(t.waktuTransaksi)),
                        escapeCsv(t.namaPelanggan.ifBlank { "Umum" }),
                        escapeCsv(t.metodePembayaran),
                        escapeCsv(itemsText),
                        t.subtotal.toString(),
                        t.diskonRupiah.toString(),
                        t.totalBayar.toString(),
                        t.totalHpp.toString(),
                        laba.toString(),
                        t.uangDiterima.toString(),
                        t.kembalian.toString()
                    ).joinToString(",")
                )
            }

            if (pengeluaranList.isNotEmpty()) {
                sb.appendLine()
                sb.appendLine("PENGELUARAN KAS KECIL")
                sb.appendLine("Waktu,Keterangan,Nominal")
                pengeluaranList.forEach { p ->
                    sb.appendLine(
                        listOf(
                            escapeCsv(CurrencyFormatter.formatDateTime(p.waktu)),
                            escapeCsv(p.keterangan),
                            p.nominal.toString()
                        ).joinToString(",")
                    )
                }
            }

            if (wasteList.isNotEmpty()) {
                sb.appendLine()
                sb.appendLine("LOG BAHAN RUSAK / WASTE")
                sb.appendLine("Waktu,Nama Bahan,Jumlah,Satuan,Alasan,Nilai Kerugian HPP")
                wasteList.forEach { w ->
                    sb.appendLine(
                        listOf(
                            escapeCsv(CurrencyFormatter.formatDateTime(w.waktu)),
                            escapeCsv(w.namaBahan),
                            w.jumlahRusak.toString(),
                            escapeCsv(w.satuan),
                            escapeCsv(w.alasan),
                            w.nilaiKerugianHpp.toString()
                        ).joinToString(",")
                    )
                }
            }

            FileOutputStream(csvFile).use { fos ->
                fos.write(sb.toString().toByteArray(Charsets.UTF_8))
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                csvFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Laporan KopiKasir ($periodLabel)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Bagikan Laporan CSV").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(csvFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
