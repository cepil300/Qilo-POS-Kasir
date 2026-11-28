package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.local.entity.LogWaste
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.TransaksiWithDetails
import com.example.ui.viewmodel.FinancialSummary
import com.example.ui.viewmodel.ProductProfitStat
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Menghasilkan file PDF Laporan Keuangan KopiKasir (A4) dan membagikannya via Android ShareSheet.
 */
object PdfReportGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val MARGIN_TOP = 38f
    private const val MARGIN_BOTTOM = 42f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)

    fun exportAndShareReport(
        context: Context,
        pengaturan: PengaturanToko,
        periodLabel: String,
        summary: FinancialSummary,
        productProfits: List<ProductProfitStat>,
        transaksiList: List<TransaksiWithDetails>,
        pengeluaranList: List<PengeluaranKas>,
        wasteList: List<LogWaste>
    ): Result<File> {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply {
                if (!exists()) mkdirs()
            }
            val fileStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val pdfFile = File(exportDir, "Laporan_KopiKasir_$fileStamp.pdf")

            val document = PdfDocument()
            try {
                val writer = ReportPdfWriter(document)
                writer.writeHeader(pengaturan, periodLabel)
                writer.writeSummarySection(summary)

                if (productProfits.isNotEmpty()) {
                    writer.writeProductProfitSection(productProfits)
                }
                if (transaksiList.isNotEmpty()) {
                    writer.writeTransaksiSection(transaksiList)
                }
                if (pengeluaranList.isNotEmpty()) {
                    writer.writePengeluaranSection(pengeluaranList)
                }
                if (wasteList.isNotEmpty()) {
                    writer.writeWasteSection(wasteList)
                }
                writer.finishCurrentPage()

                FileOutputStream(pdfFile).use { fos ->
                    document.writeTo(fos)
                }
            } finally {
                document.close()
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Laporan Keuangan (${pengaturan.namaToko.ifBlank { "KopiKasir" }} - $periodLabel)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Bagikan Laporan PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(pdfFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private class ReportPdfWriter(private val document: PdfDocument) {
        private var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        private var canvas: Canvas = Canvas()
        private var y = MARGIN_TOP

        private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
        }
        private val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7280")
            textSize = 10f
        }
        private val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#169B56")
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
        }
        private val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 9.5f
        }
        private val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 9.5f
            typeface = Typeface.DEFAULT_BOLD
        }
        private val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7280")
            textSize = 8.5f
        }
        private val rightBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
        }
        private val rightBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.DEFAULT_BOLD
        }
        private val borderPaint = Paint().apply {
            color = Color.parseColor("#E5E7EB")
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }
        private val fillCardPaint = Paint().apply {
            color = Color.parseColor("#F5FBF7")
            style = Paint.Style.FILL
        }
        private val fillHeaderRowPaint = Paint().apply {
            color = Color.parseColor("#F3F4F6")
            style = Paint.Style.FILL
        }

        init {
            startNewPage()
        }

        private fun startNewPage() {
            currentPage?.let { document.finishPage(it) }
            pageNumber++
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            currentPage = document.startPage(pageInfo)
            canvas = currentPage!!.canvas
            canvas.drawColor(Color.WHITE)
            y = MARGIN_TOP
        }

        fun finishCurrentPage() {
            currentPage?.let {
                drawPageFooter()
                document.finishPage(it)
            }
            currentPage = null
        }

        private fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                drawPageFooter()
                startNewPage()
            }
        }

        private fun drawPageFooter() {
            val footerText = "Dicetak dari ${CurrencyFormatter.formatDateTime(System.currentTimeMillis())}  •  Halaman $pageNumber"
            canvas.drawLine(MARGIN_X, PAGE_HEIGHT - 28f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 28f, borderPaint)
            canvas.drawText(footerText, MARGIN_X, PAGE_HEIGHT - 14f, mutedPaint)
        }

        fun writeHeader(pengaturan: PengaturanToko, periodLabel: String) {
            val storeName = pengaturan.namaToko.ifBlank { "KOPI KASIR" }
            canvas.drawText(storeName, MARGIN_X, y + 14f, titlePaint)
            y += 20f
            if (pengaturan.alamatDanTelepon.isNotBlank()) {
                canvas.drawText(pengaturan.alamatDanTelepon, MARGIN_X, y + 9f, subtitlePaint)
                y += 14f
            }
            canvas.drawText("Laporan Keuangan • Periode: $periodLabel", MARGIN_X, y + 10f, sectionPaint)
            y += 18f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, borderPaint)
            y += 14f
        }

        fun writeSummarySection(summary: FinancialSummary) {
            ensureSpace(165f)
            canvas.drawText("RINGKASAN KEUANGAN", MARGIN_X, y + 10f, sectionPaint)
            y += 16f

            val cardRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 46f)
            canvas.drawRoundRect(cardRect, 8f, 8f, fillCardPaint)
            canvas.drawRoundRect(cardRect, 8f, 8f, borderPaint)

            canvas.drawText("Laba Bersih", MARGIN_X + 12f, y + 17f, mutedPaint)
            val netPaint = TextPaint(boldBodyPaint).apply {
                textSize = 14f
                color = if (summary.keuntunganBersih >= 0L) Color.parseColor("#169B56") else Color.parseColor("#DC2626")
            }
            canvas.drawText(CurrencyFormatter.formatRupiah(summary.keuntunganBersih), MARGIN_X + 12f, y + 36f, netPaint)

            canvas.drawText("Omzet Penjualan", MARGIN_X + 220f, y + 17f, mutedPaint)
            canvas.drawText(CurrencyFormatter.formatRupiah(summary.omzetKotor), MARGIN_X + 220f, y + 36f, boldBodyPaint)

            canvas.drawText("Transaksi", MARGIN_X + 380f, y + 17f, mutedPaint)
            canvas.drawText("${summary.jumlahTransaksi} transaksi", MARGIN_X + 380f, y + 36f, boldBodyPaint)
            y += 56f

            val rows = listOf(
                "Penjualan Tunai" to CurrencyFormatter.formatRupiah(summary.omzetTunai),
                "Penjualan QRIS" to CurrencyFormatter.formatRupiah(summary.omzetQris),
                "Laba Kotor (Omzet - HPP)" to CurrencyFormatter.formatRupiah(summary.labaKotor),
                "Modal Terjual (HPP Bahan)" to CurrencyFormatter.formatRupiah(summary.hppTerpakai),
                "Waste / Bahan Rusak" to CurrencyFormatter.formatRupiah(summary.nilaiWaste),
                "Pengeluaran Kas Kecil" to CurrencyFormatter.formatRupiah(summary.totalKasKecil),
                "Arus Kas Bersih (Masuk - Keluar)" to CurrencyFormatter.formatRupiah(summary.arusKasBersih),
                "Nilai Stok Saat Ini" to CurrencyFormatter.formatRupiah(summary.totalNilaiStok)
            )
            rows.forEach { (label, value) ->
                ensureSpace(18f)
                canvas.drawText(label, MARGIN_X + 4f, y + 11f, bodyPaint)
                canvas.drawText(value, PAGE_WIDTH - MARGIN_X - 4f, y + 11f, rightBoldPaint)
                y += 16f
                canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, borderPaint)
                y += 2f
            }
            y += 12f
        }

        fun writeProductProfitSection(products: List<ProductProfitStat>) {
            ensureSpace(50f)
            canvas.drawText("LABA PER PRODUK (${products.size})", MARGIN_X, y + 10f, sectionPaint)
            y += 16f
            drawTableHeader(
                listOf(
                    Triple("Nama Menu", MARGIN_X + 6f, false),
                    Triple("Terjual", MARGIN_X + 260f, true),
                    Triple("Omzet", MARGIN_X + 390f, true),
                    Triple("Laba Kotor", PAGE_WIDTH - MARGIN_X - 6f, true)
                )
            )
            products.forEach { item ->
                ensureSpace(18f)
                canvas.drawText(ellipsize(item.namaMenu, 34), MARGIN_X + 6f, y + 11f, bodyPaint)
                canvas.drawText("${item.qtyTerjual}x", MARGIN_X + 260f, y + 11f, rightBodyPaint)
                canvas.drawText(CurrencyFormatter.formatRupiah(item.totalPenjualan), MARGIN_X + 390f, y + 11f, rightBodyPaint)
                canvas.drawText(CurrencyFormatter.formatRupiah(item.laba), PAGE_WIDTH - MARGIN_X - 6f, y + 11f, rightBoldPaint)
                y += 16f
                canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, borderPaint)
                y += 2f
            }
            y += 12f
        }

        fun writeTransaksiSection(transaksiList: List<TransaksiWithDetails>) {
            ensureSpace(50f)
            canvas.drawText("DAFTAR TRANSAKSI PENJUALAN (${transaksiList.size})", MARGIN_X, y + 10f, sectionPaint)
            y += 16f
            drawTableHeader(
                listOf(
                    Triple("No. Struk & Waktu", MARGIN_X + 6f, false),
                    Triple("Metode", MARGIN_X + 250f, false),
                    Triple("HPP", MARGIN_X + 365f, true),
                    Triple("Total", PAGE_WIDTH - MARGIN_X - 6f, true)
                )
            )
            transaksiList.forEach { twd ->
                ensureSpace(26f)
                val t = twd.transaksi
                val itemsSummary = twd.details.joinToString(", ") { "${it.qty}x ${it.namaMenu}" }
                canvas.drawText("${t.nomorStruk} • ${CurrencyFormatter.formatDateTime(t.waktuTransaksi)}", MARGIN_X + 6f, y + 10f, boldBodyPaint)
                canvas.drawText(t.metodePembayaran, MARGIN_X + 250f, y + 10f, bodyPaint)
                canvas.drawText(CurrencyFormatter.formatRupiah(t.totalHpp), MARGIN_X + 365f, y + 10f, rightBodyPaint)
                canvas.drawText(CurrencyFormatter.formatRupiah(t.totalBayar), PAGE_WIDTH - MARGIN_X - 6f, y + 10f, rightBoldPaint)
                y += 13f
                canvas.drawText(ellipsize(itemsSummary, 72), MARGIN_X + 6f, y + 8f, mutedPaint)
                y += 12f
                canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, borderPaint)
                y += 2f
            }
            y += 12f
        }

        fun writePengeluaranSection(pengeluaranList: List<PengeluaranKas>) {
            ensureSpace(45f)
            canvas.drawText("PENGELUARAN KAS KECIL (${pengeluaranList.size})", MARGIN_X, y + 10f, sectionPaint)
            y += 16f
            pengeluaranList.forEach { p ->
                ensureSpace(18f)
                canvas.drawText(
                    "${CurrencyFormatter.formatDateTime(p.waktu)} — ${ellipsize(p.keterangan, 42)}",
                    MARGIN_X + 6f,
                    y + 11f,
                    bodyPaint
                )
                canvas.drawText(
                    "-${CurrencyFormatter.formatRupiah(p.nominal)}",
                    PAGE_WIDTH - MARGIN_X - 6f,
                    y + 11f,
                    rightBoldPaint
                )
                y += 16f
                canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, borderPaint)
                y += 2f
            }
            y += 12f
        }

        fun writeWasteSection(wasteList: List<LogWaste>) {
            ensureSpace(45f)
            canvas.drawText("LOG WASTE / BAHAN RUSAK (${wasteList.size})", MARGIN_X, y + 10f, sectionPaint)
            y += 16f
            wasteList.forEach { w ->
                ensureSpace(18f)
                canvas.drawText(
                    "${w.namaBahan} (-${CurrencyFormatter.formatStok(w.jumlahRusak, w.satuan)}) • ${ellipsize(w.alasan, 26)}",
                    MARGIN_X + 6f,
                    y + 11f,
                    bodyPaint
                )
                canvas.drawText(
                    CurrencyFormatter.formatRupiah(w.nilaiKerugianHpp),
                    PAGE_WIDTH - MARGIN_X - 6f,
                    y + 11f,
                    rightBoldPaint
                )
                y += 16f
                canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, borderPaint)
                y += 2f
            }
            y += 10f
        }

        private fun drawTableHeader(columns: List<Triple<String, Float, Boolean>>) {
            canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 18f, fillHeaderRowPaint)
            columns.forEach { (label, x, rightAlign) ->
                val p = TextPaint(boldBodyPaint).apply {
                    textAlign = if (rightAlign) Paint.Align.RIGHT else Paint.Align.LEFT
                }
                canvas.drawText(label, x, y + 12f, p)
            }
            y += 20f
        }

        private fun ellipsize(text: String, maxChars: Int): String {
            return if (text.length <= maxChars) text else text.take(maxChars - 3) + "..."
        }
    }
}
