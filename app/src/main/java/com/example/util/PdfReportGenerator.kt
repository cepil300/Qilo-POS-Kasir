package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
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
import kotlin.math.roundToInt

/**
 * Menghasilkan file PDF Laporan Keuangan Qilo (A4):
 * - Halaman 1+: Ringkasan Keuangan, Laba per Produk, Rincian Transaksi, Kas Kecil, Waste
 * - Halaman 2 (dan 3 jika lanjut): Tabel Rekap Cash Flow Harian 1 Bulan (Tanggal 1 s/d akhir bulan)
 */
object PdfReportGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val TABLE_MARGIN_X = 22f
    private const val MARGIN_TOP = 38f
    private const val MARGIN_BOTTOM = 42f

    fun exportAndShareReport(
        context: Context,
        pengaturan: PengaturanToko,
        periodLabel: String,
        summary: FinancialSummary,
        productProfits: List<ProductProfitStat>,
        transaksiList: List<TransaksiWithDetails>,
        pengeluaranList: List<PengeluaranKas>,
        wasteList: List<LogWaste>,
        monthlyRecap: MonthlyCashFlowRecap
    ): Result<File> {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply {
                if (!exists()) mkdirs()
            }
            val fileStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val pdfFile = File(exportDir, "Laporan_Qilo_$fileStamp.pdf")

            val document = PdfDocument()
            try {
                val writer = ReportPdfWriter(document)
                // Halaman 1 (+ lanjutan bila transaksi panjang)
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

                // Halaman 2 (& Halaman 3 bila melampaui 1 halaman): Tabel Rekap Harian 1 Bulan
                writer.writeMonthlyRecapSection(monthlyRecap)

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
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "Laporan Keuangan (${pengaturan.namaToko.ifBlank { "Qilo" }} - $periodLabel)"
                )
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
        private val gridBorderPaint = Paint().apply {
            color = Color.parseColor("#111827")
            strokeWidth = 0.9f
            style = Paint.Style.STROKE
        }
        private val fillCardPaint = Paint().apply {
            color = Color.parseColor("#F5FBF7")
            style = Paint.Style.FILL
        }
        private val fillWhitePaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        private val fillSubtleTotalPaint = Paint().apply {
            color = Color.parseColor("#F9FAFB")
            style = Paint.Style.FILL
        }

        init {
            startNewPage()
        }

        private fun startNewPage() {
            currentPage?.let {
                drawPageFooter()
                document.finishPage(it)
            }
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
                startNewPage()
            }
        }

        private fun drawPageFooter() {
            val footerText = "Dicetak dari ${CurrencyFormatter.formatDateTime(System.currentTimeMillis())}  •  Halaman $pageNumber"
            canvas.drawLine(MARGIN_X, PAGE_HEIGHT - 28f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 28f, borderPaint)
            canvas.drawText(footerText, MARGIN_X, PAGE_HEIGHT - 14f, mutedPaint)
        }

        fun writeHeader(pengaturan: PengaturanToko, periodLabel: String) {
            val storeName = pengaturan.namaToko.ifBlank { "QILO" }
            canvas.drawText(storeName, MARGIN_X, y + 14f, titlePaint)
            y += 20f
            val addressAndPhone = listOf(pengaturan.alamatDanTelepon.trim(), pengaturan.nomorHp.trim())
                .filter { it.isNotBlank() }
                .joinToString(" • ")
            if (addressAndPhone.isNotBlank()) {
                canvas.drawText(addressAndPhone, MARGIN_X, y + 9f, subtitlePaint)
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
                "Cash Out (Kas Kecil Tunai)" to CurrencyFormatter.formatRupiah(summary.totalKasKecilCash),
                "QRIS Out (Kas Kecil QRIS)" to CurrencyFormatter.formatRupiah(summary.totalKasKecilQris),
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
            ensureSpace(56f)
            canvas.drawText("LABA PER PRODUK (${products.size})", MARGIN_X, y + 10f, sectionPaint)
            y += 16f

            val colWidths = floatArrayOf(213f, 70f, 120f, 120f)
            val headers = listOf("Nama Menu", "Terjual", "Omzet", "Laba Kotor")
            drawGridHeaderRow(MARGIN_X, colWidths, headers, headerHeight = 24f, textSize = 9.8f)

            val cellTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = 8.6f
                textAlign = Paint.Align.LEFT
            }

            products.forEach { item ->
                val rowHeight = 22f
                if (y + rowHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                    startNewPage()
                    drawGridHeaderRow(MARGIN_X, colWidths, headers, headerHeight = 24f, textSize = 9.8f)
                }
                val values = listOf(
                    ellipsize(item.namaMenu, 34),
                    "${item.qtyTerjual}",
                    CurrencyFormatter.formatRupiahCompact(item.totalPenjualan),
                    CurrencyFormatter.formatRupiahCompact(item.laba)
                )
                drawGridDataRow(MARGIN_X, colWidths, values, rowHeight, cellTextPaint)
            }
            y += 12f
        }

        fun writeTransaksiSection(transaksiList: List<TransaksiWithDetails>) {
            ensureSpace(56f)
            canvas.drawText("DAFTAR TRANSAKSI PENJUALAN (${transaksiList.size})", MARGIN_X, y + 10f, sectionPaint)
            y += 16f

            val colWidths = floatArrayOf(233f, 80f, 105f, 105f)
            val headers = listOf("No. Struk & Waktu", "Metode", "HPP", "Total")
            drawGridHeaderRow(MARGIN_X, colWidths, headers, headerHeight = 24f, textSize = 9.5f)

            val cellTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = 8.3f
                textAlign = Paint.Align.LEFT
            }

            transaksiList.forEach { twd ->
                val rowHeight = 30f
                if (y + rowHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                    startNewPage()
                    drawGridHeaderRow(MARGIN_X, colWidths, headers, headerHeight = 24f, textSize = 9.5f)
                }
                val t = twd.transaksi
                val kasirName = t.namaKasir.ifBlank { "Pemilik" }
                val itemsSummary = twd.details.joinToString(", ") { "${it.qty}x ${it.namaMenu}" }
                val voidPrefix = if (t.isVoid) "[VOID] " else ""

                var cursorX = MARGIN_X
                for (i in colWidths.indices) {
                    val right = cursorX + colWidths[i]
                    canvas.drawRect(cursorX, y, right, y + rowHeight, fillWhitePaint)
                    canvas.drawRect(cursorX, y, right, y + rowHeight, gridBorderPaint)
                    cursorX = right
                }

                canvas.drawText(
                    "$voidPrefix${t.nomorStruk} • ${CurrencyFormatter.formatDateTime(t.waktuTransaksi)}",
                    MARGIN_X + 6f,
                    y + 12f,
                    cellTextPaint
                )
                canvas.drawText(
                    ellipsize("Kasir: $kasirName • ${t.tipePesanan} • $itemsSummary", 42),
                    MARGIN_X + 6f,
                    y + 23f,
                    mutedPaint
                )
                val midBaselineY = y + (rowHeight / 2f) + 3.0f
                canvas.drawText(if (t.isVoid) "VOID" else t.metodePembayaran, MARGIN_X + colWidths[0] + 6f, midBaselineY, cellTextPaint)
                canvas.drawText(
                    if (t.isVoid) "Rp 0" else CurrencyFormatter.formatRupiahCompact(t.totalHpp),
                    MARGIN_X + colWidths[0] + colWidths[1] + 6f,
                    midBaselineY,
                    cellTextPaint
                )
                canvas.drawText(
                    if (t.isVoid) "Rp 0" else CurrencyFormatter.formatRupiahCompact(t.totalBayar),
                    MARGIN_X + colWidths[0] + colWidths[1] + colWidths[2] + 6f,
                    midBaselineY,
                    cellTextPaint
                )
                y += rowHeight
            }
            y += 12f
        }

        fun writePengeluaranSection(pengeluaranList: List<PengeluaranKas>) {
            ensureSpace(45f)
            canvas.drawText("PENGELUARAN KAS KECIL (${pengeluaranList.size})", MARGIN_X, y + 10f, sectionPaint)
            y += 16f
            pengeluaranList.forEach { p ->
                ensureSpace(18f)
                val metodeLabel = if (p.metodePembayaran.equals("QRIS", ignoreCase = true)) "QRIS Out" else "Cash Out"
                canvas.drawText(
                    "${CurrencyFormatter.formatDateTime(p.waktu)} [$metodeLabel] — ${ellipsize(p.keterangan, 36)}",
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

        fun writeMonthlyRecapSection(recap: MonthlyCashFlowRecap) {
            // Selalu mulai di halaman baru (Halaman 2+)
            startNewPage()

            // 7 Kolom: TGL, TUNAI, QRIS, CASH OUT, QRIS OUT, TOTAL, CATATAN (total 551f di A4 595f dengan margin 22f)
            val colWidths = floatArrayOf(28f, 76f, 76f, 76f, 76f, 82f, 137f)
            val colLefts = FloatArray(colWidths.size)
            var cursorX = TABLE_MARGIN_X
            for (i in colWidths.indices) {
                colLefts[i] = cursorX
                cursorX += colWidths[i]
            }

            val titleLeftPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#169B56")
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.LEFT
            }
            val headerCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = 8.8f
                typeface = Typeface.DEFAULT
                textAlign = Paint.Align.CENTER
            }
            val cellTglPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = 8.2f
                typeface = Typeface.DEFAULT
                textAlign = Paint.Align.CENTER
            }
            val cellValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = 8.1f
                typeface = Typeface.DEFAULT
                textAlign = Paint.Align.LEFT
            }
            val cellNotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = 8.0f
                typeface = Typeface.DEFAULT
            }

            fun drawRecapTitle(isContinuation: Boolean) {
                val titleText = if (isContinuation) {
                    "REKAP BULANAN ${recap.monthYearTitle} (LANJUTAN)"
                } else {
                    "REKAP BULANAN ${recap.monthYearTitle}"
                }
                canvas.drawText(titleText, TABLE_MARGIN_X, y + 12f, titleLeftPaint)
                y += 20f
            }

            fun drawRecapHeaderRow() {
                val headerHeight = 25f
                val headers = listOf("TGL", "TUNAI", "QRIS", "CASH OUT", "QRIS OUT", "TOTAL", "CATATAN")
                for (i in headers.indices) {
                    val left = colLefts[i]
                    val right = left + colWidths[i]
                    canvas.drawRect(left, y, right, y + headerHeight, fillWhitePaint)
                    canvas.drawRect(left, y, right, y + headerHeight, gridBorderPaint)

                    val textY = y + (headerHeight / 2f) + 3.2f
                    canvas.drawText(headers[i], (left + right) / 2f, textY, headerCellPaint)
                }
                y += headerHeight
            }

            drawRecapTitle(isContinuation = false)
            drawRecapHeaderRow()

            val noteMaxWidth = (colWidths[6] - 10f).roundToInt().coerceAtLeast(20)

            recap.rows.forEach { row ->
                val noteLayout = if (row.catatan.isNotBlank()) {
                    StaticLayout.Builder
                        .obtain(row.catatan, 0, row.catatan.length, cellNotePaint, noteMaxWidth)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .setLineSpacing(1.2f, 1f)
                        .build()
                } else {
                    null
                }
                val rowHeight = maxOf(20.5f, (noteLayout?.height?.toFloat() ?: 0f) + 8f)

                if (y + rowHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                    startNewPage()
                    drawRecapTitle(isContinuation = true)
                    drawRecapHeaderRow()
                }

                for (i in 0 until 7) {
                    val left = colLefts[i]
                    val right = left + colWidths[i]
                    canvas.drawRect(left, y, right, y + rowHeight, fillWhitePaint)
                    canvas.drawRect(left, y, right, y + rowHeight, gridBorderPaint)
                }

                val baselineY = y + (rowHeight / 2f) + 3.0f

                // 1. TGL
                canvas.drawText(
                    row.dayOfMonth.toString(),
                    (colLefts[0] + colLefts[0] + colWidths[0]) / 2f,
                    baselineY,
                    cellTglPaint
                )
                // 2. TUNAI
                canvas.drawText(
                    CurrencyFormatter.formatRupiahCompact(row.tunai),
                    colLefts[1] + 5f,
                    baselineY,
                    cellValuePaint
                )
                // 3. QRIS
                canvas.drawText(
                    CurrencyFormatter.formatRupiahCompact(row.qris),
                    colLefts[2] + 5f,
                    baselineY,
                    cellValuePaint
                )
                // 4. CASH OUT (Kas Kecil Cash)
                canvas.drawText(
                    CurrencyFormatter.formatRupiahCompact(row.kasKecilCash),
                    colLefts[3] + 5f,
                    baselineY,
                    cellValuePaint
                )
                // 5. QRIS OUT (Kas Kecil QRIS)
                canvas.drawText(
                    CurrencyFormatter.formatRupiahCompact(row.kasKecilQris),
                    colLefts[4] + 5f,
                    baselineY,
                    cellValuePaint
                )
                // 6. TOTAL
                canvas.drawText(
                    CurrencyFormatter.formatRupiahCompact(row.total),
                    colLefts[5] + 5f,
                    baselineY,
                    cellValuePaint
                )
                // 7. CATATAN
                if (noteLayout != null) {
                    val noteTopY = y + ((rowHeight - noteLayout.height) / 2f)
                    canvas.save()
                    canvas.translate(colLefts[6] + 5f, noteTopY)
                    noteLayout.draw(canvas)
                    canvas.restore()
                }

                y += rowHeight
            }

            // Baris Terakhir: Summary TOTAL
            val summaryHeight = 23f
            if (y + summaryHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                startNewPage()
                drawRecapTitle(isContinuation = true)
                drawRecapHeaderRow()
            }

            val summaryTexts = listOf(
                "TOTAL",
                CurrencyFormatter.formatRupiahCompact(recap.totalTunai),
                CurrencyFormatter.formatRupiahCompact(recap.totalQris),
                CurrencyFormatter.formatRupiahCompact(recap.totalKasKecilCash),
                CurrencyFormatter.formatRupiahCompact(recap.totalKasKecilQris),
                CurrencyFormatter.formatRupiahCompact(recap.grandTotal),
                ""
            )

            val summaryBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                typeface = Typeface.DEFAULT_BOLD
            }

            for (i in 0 until 7) {
                val left = colLefts[i]
                val right = left + colWidths[i]
                canvas.drawRect(left, y, right, y + summaryHeight, fillSubtleTotalPaint)
                canvas.drawRect(left, y, right, y + summaryHeight, gridBorderPaint)

                val p = TextPaint(summaryBoldPaint).apply {
                    textSize = when (i) {
                        0 -> 7.6f
                        5 -> 8.2f
                        else -> 8.0f
                    }
                }
                val textY = y + (summaryHeight / 2f) + 3.0f
                when (i) {
                    0 -> {
                        p.textAlign = Paint.Align.CENTER
                        canvas.drawText(summaryTexts[i], (left + right) / 2f, textY, p)
                    }
                    6 -> Unit
                    else -> {
                        p.textAlign = Paint.Align.LEFT
                        canvas.drawText(summaryTexts[i], left + 5f, textY, p)
                    }
                }
            }
            y += summaryHeight + 14f

            // Tabel Total Akhir Bersih (CASH = Tunai - Cash Out, QRIS = QRIS - QRIS Out, TOTAL = Cash + QRIS)
            val netCash = recap.totalTunai - recap.totalKasKecilCash
            val netQris = recap.totalQris - recap.totalKasKecilQris
            val netTotal = netCash + netQris

            val netTableNeededHeight = 76f
            if (y + netTableNeededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                startNewPage()
            }

            val netTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#169B56")
                textSize = 10f
                typeface = Typeface.DEFAULT_BOLD
            }
            canvas.drawText("TOTAL AKHIR BERSIH", TABLE_MARGIN_X, y + 10f, netTitlePaint)
            y += 15f

            val totalTableWidth = colWidths.sum()
            val netColWidth = totalTableWidth / 3f
            val netHeaders = listOf("CASH", "QRIS", "TOTAL")
            val netHeaderHeight = 23f
            for (i in 0 until 3) {
                val left = TABLE_MARGIN_X + (i * netColWidth)
                val right = if (i == 2) TABLE_MARGIN_X + totalTableWidth else left + netColWidth
                canvas.drawRect(left, y, right, y + netHeaderHeight, fillWhitePaint)
                canvas.drawRect(left, y, right, y + netHeaderHeight, gridBorderPaint)

                val hp = TextPaint(headerCellPaint).apply {
                    textSize = 9.2f
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(
                    netHeaders[i],
                    (left + right) / 2f,
                    y + (netHeaderHeight / 2f) + 3.2f,
                    hp
                )
            }
            y += netHeaderHeight

            val netValues = listOf(netCash, netQris, netTotal)
            val netValueHeight = 25f
            for (i in 0 until 3) {
                val left = TABLE_MARGIN_X + (i * netColWidth)
                val right = if (i == 2) TABLE_MARGIN_X + totalTableWidth else left + netColWidth
                canvas.drawRect(left, y, right, y + netValueHeight, fillWhitePaint)
                canvas.drawRect(left, y, right, y + netValueHeight, gridBorderPaint)

                val value = netValues[i]
                val vp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 9.5f
                    typeface = if (i == 2) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                    textAlign = Paint.Align.LEFT
                    color = Color.parseColor("#111827")
                }
                canvas.drawText(
                    CurrencyFormatter.formatRupiahCompact(value),
                    left + 8f,
                    y + (netValueHeight / 2f) + 3.4f,
                    vp
                )
            }
            y += netValueHeight + 11f
            canvas.drawText(
                "Ket: CASH = Tunai - Cash Out  •  QRIS = QRIS - QRIS Out  •  TOTAL = Cash + QRIS",
                TABLE_MARGIN_X,
                y,
                mutedPaint
            )
            y += 10f
        }

        private fun drawGridHeaderRow(
            startX: Float,
            colWidths: FloatArray,
            headers: List<String>,
            headerHeight: Float,
            textSize: Float
        ) {
            val headerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                this.textSize = textSize
                typeface = Typeface.DEFAULT
                textAlign = Paint.Align.CENTER
            }
            var cursorX = startX
            for (i in headers.indices) {
                val right = cursorX + colWidths[i]
                canvas.drawRect(cursorX, y, right, y + headerHeight, fillWhitePaint)
                canvas.drawRect(cursorX, y, right, y + headerHeight, gridBorderPaint)
                canvas.drawText(
                    headers[i],
                    (cursorX + right) / 2f,
                    y + (headerHeight / 2f) + 3.4f,
                    headerTextPaint
                )
                cursorX = right
            }
            y += headerHeight
        }

        private fun drawGridDataRow(
            startX: Float,
            colWidths: FloatArray,
            values: List<String>,
            rowHeight: Float,
            textPaint: TextPaint
        ) {
            var cursorX = startX
            val baselineY = y + (rowHeight / 2f) + 3.0f
            for (i in values.indices) {
                val right = cursorX + colWidths[i]
                canvas.drawRect(cursorX, y, right, y + rowHeight, fillWhitePaint)
                canvas.drawRect(cursorX, y, right, y + rowHeight, gridBorderPaint)
                canvas.drawText(values[i], cursorX + 6f, baselineY, textPaint)
                cursorX = right
            }
            y += rowHeight
        }

        private fun ellipsize(text: String, maxChars: Int): String {
            return if (text.length <= maxChars) text else text.take(maxChars - 3) + "..."
        }
    }
}
