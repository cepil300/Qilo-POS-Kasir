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

    private const val SEP = ";"
    private const val CRLF = "\r\n"

    fun exportAndShareReport(
        context: Context,
        periodLabel: String,
        monthlyRecap: MonthlyCashFlowRecap,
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

            // Baris metadata paling atas agar Microsoft Excel wilayah Indonesia otomatis memisahkan kolom dengan titik koma (;)
            sb.append("sep=").append(SEP).append(CRLF)

            // =========================================================================
            // BAGIAN 1: TABEL REKAP HARIAN 1 BULAN (Tanggal 1 s/d akhir bulan)
            // =========================================================================
            sb.append(csvRow(listOf(escapeText("REKAP HARIAN ${monthlyRecap.monthYearTitle}")))).append(CRLF)
            sb.append(
                csvRow(
                    listOf(
                        escapeText("TGL"),
                        escapeText("TUNAI"),
                        escapeText("QRIS"),
                        escapeText("CASH OUT"),
                        escapeText("QRIS OUT"),
                        escapeText("TOTAL"),
                        escapeText("CATATAN")
                    )
                )
            ).append(CRLF)

            monthlyRecap.rows.forEach { row ->
                sb.append(
                    csvRow(
                        listOf(
                            row.dayOfMonth.toString(),
                            row.tunai.toString(),
                            row.qris.toString(),
                            row.kasKecilCash.toString(),
                            row.kasKecilQris.toString(),
                            row.total.toString(),
                            escapeText(row.catatan)
                        )
                    )
                ).append(CRLF)
            }

            // Baris Summary TOTAL (angka murni agar siap pakai rumus =SUM(...) di Excel/Sheets)
            sb.append(
                csvRow(
                    listOf(
                        escapeText("TOTAL"),
                        monthlyRecap.totalTunai.toString(),
                        monthlyRecap.totalQris.toString(),
                        monthlyRecap.totalKasKecilCash.toString(),
                        monthlyRecap.totalKasKecilQris.toString(),
                        monthlyRecap.grandTotal.toString(),
                        escapeText("")
                    )
                )
            ).append(CRLF)

            val netCash = monthlyRecap.totalTunai - monthlyRecap.totalKasKecilCash
            val netQris = monthlyRecap.totalQris - monthlyRecap.totalKasKecilQris
            val netTotal = netCash + netQris

            sb.append(CRLF)
            sb.append(csvRow(listOf(escapeText("TOTAL AKHIR BERSIH")))).append(CRLF)
            sb.append(csvRow(listOf(escapeText("CASH"), escapeText("QRIS"), escapeText("TOTAL")))).append(CRLF)
            sb.append(csvRow(listOf(netCash.toString(), netQris.toString(), netTotal.toString()))).append(CRLF)

            // Pemisah baris kosong antar tabel
            sb.append(CRLF)

            // =========================================================================
            // BAGIAN 2: TABEL RINCIAN TRANSAKSI
            // =========================================================================
            sb.append(csvRow(listOf(escapeText("RINCIAN TRANSAKSI ($periodLabel)")))).append(CRLF)
            sb.append(
                csvRow(
                    listOf(
                        escapeText("No Struk"),
                        escapeText("Tanggal & Waktu"),
                        escapeText("Kasir"),
                        escapeText("Metode Bayar"),
                        escapeText("Daftar Item"),
                        escapeText("Total Penjualan"),
                        escapeText("Total HPP"),
                        escapeText("Keuntungan Bersih")
                    )
                )
            ).append(CRLF)

            transaksiList.forEach { twd ->
                val t = twd.transaksi
                val itemsText = twd.details.joinToString(" | ") { d ->
                    val addOnText = if (d.addOnsSummary.isNotBlank()) " (${d.addOnsSummary})" else ""
                    "${d.qty}x ${d.namaMenu}$addOnText"
                }
                val totalPenjualanExport = if (t.isVoid) 0L else t.totalBayar
                val totalHppExport = if (t.isVoid) 0L else t.totalHpp
                val keuntunganBersih = totalPenjualanExport - totalHppExport
                val kasirLabel = t.namaKasir.ifBlank { "Owner" }
                val strukLabel = if (t.isVoid) "[VOID] ${t.nomorStruk}" else t.nomorStruk
                val tipeLabel = if (t.tipePesanan == "Dine-In" && t.nomorMeja.isNotBlank()) {
                    "${t.tipePesanan} (${t.nomorMeja})"
                } else {
                    t.tipePesanan.ifBlank { "Dine-In" }
                }

                sb.append(
                    csvRow(
                        listOf(
                            escapeText(strukLabel),
                            escapeText(CurrencyFormatter.formatDateTime(t.waktuTransaksi)),
                            escapeText(kasirLabel),
                            escapeText("${t.metodePembayaran} • $tipeLabel"),
                            escapeText(itemsText),
                            totalPenjualanExport.toString(),
                            totalHppExport.toString(),
                            keuntunganBersih.toString()
                        )
                    )
                ).append(CRLF)
            }

            if (pengeluaranList.isNotEmpty()) {
                sb.append(CRLF)
                sb.append(csvRow(listOf(escapeText("RINCIAN PENGELUARAN KAS KECIL ($periodLabel)")))).append(CRLF)
                sb.append(csvRow(listOf(escapeText("Tanggal & Waktu"), escapeText("Metode"), escapeText("Keterangan"), escapeText("Nominal")))).append(CRLF)
                pengeluaranList.forEach { p ->
                    val metodeLabel = if (p.metodePembayaran.equals("QRIS", ignoreCase = true)) "QRIS Out" else "Cash Out"
                    sb.append(
                        csvRow(
                            listOf(
                                escapeText(CurrencyFormatter.formatDateTime(p.waktu)),
                                escapeText(metodeLabel),
                                escapeText(p.keterangan),
                                p.nominal.toString()
                            )
                        )
                    ).append(CRLF)
                }
            }

            if (wasteList.isNotEmpty()) {
                sb.append(CRLF)
                sb.append(csvRow(listOf(escapeText("LOG BAHAN RUSAK / WASTE ($periodLabel)")))).append(CRLF)
                sb.append(
                    csvRow(
                        listOf(
                            escapeText("Tanggal & Waktu"),
                            escapeText("Nama Bahan"),
                            escapeText("Jumlah"),
                            escapeText("Satuan"),
                            escapeText("Alasan"),
                            escapeText("Nilai Kerugian HPP")
                        )
                    )
                ).append(CRLF)
                wasteList.forEach { w ->
                    sb.append(
                        csvRow(
                            listOf(
                                escapeText(CurrencyFormatter.formatDateTime(w.waktu)),
                                escapeText(w.namaBahan),
                                w.jumlahRusak.toString(),
                                escapeText(w.satuan),
                                escapeText(w.alasan),
                                w.nilaiKerugianHpp.toString()
                            )
                        )
                    ).append(CRLF)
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

            val chooser = Intent.createChooser(shareIntent, "Bagikan Laporan Excel/CSV").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(csvFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun csvRow(columns: List<String>): String = columns.joinToString(SEP)

    private fun escapeText(value: String): String {
        val sanitized = value
            .replace("\r\n", " ")
            .replace('\n', ' ')
            .replace('\r', ' ')
            .replace("\"", "\"\"")
            .trim()
        return "\"$sanitized\""
    }
}
