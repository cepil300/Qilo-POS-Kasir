package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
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
import com.example.data.local.entity.effectiveProfit
import com.example.data.local.entity.effectiveQris
import com.example.data.local.entity.effectiveTunai
import com.example.ui.viewmodel.FinancialSummary
import com.example.ui.viewmodel.ProductProfitStat
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Menghasilkan file PDF Laporan Keuangan & Penjualan Qilo (A4) bergaya korporat bersih:
 * - Header toko & metadata laporan di atas halaman pertama
 * - 1. Ringkasan Keuangan Utama
 * - 2. Rincian Metode Pembayaran & Rekonsiliasi Saldo
 * - 3. Rincian Pengeluaran Kas
 * - 4. Ringkasan Produk Terlaris
 * - 5. Rekap Bulanan + Total Akhir Bersih
 * - 6. Rincian Daftar Transaksi (+ Log Waste opsional)
 * - Footer konsisten "Halaman X dari Y" di setiap halaman
 */
object PdfReportGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f) // 523f
    private const val MARGIN_TOP = 38f
    private const val MARGIN_BOTTOM = 46f

    private val indonesiaLocale = Locale("id", "ID")

    fun formatPeriodRangeLabel(startMillis: Long, endMillis: Long): String {
        val s = minOf(startMillis, endMillis)
        val e = maxOf(startMillis, endMillis)
        val calStart = Calendar.getInstance(indonesiaLocale).apply { timeInMillis = s }
        val calEnd = Calendar.getInstance(indonesiaLocale).apply { timeInMillis = e }
        val fullFmt = SimpleDateFormat("dd MMM yyyy", indonesiaLocale)
        val dayMonthFmt = SimpleDateFormat("dd MMM", indonesiaLocale)
        return when {
            calStart.get(Calendar.YEAR) == calEnd.get(Calendar.YEAR) &&
                calStart.get(Calendar.DAY_OF_YEAR) == calEnd.get(Calendar.DAY_OF_YEAR) ->
                fullFmt.format(Date(s))
            calStart.get(Calendar.YEAR) == calEnd.get(Calendar.YEAR) ->
                "${dayMonthFmt.format(Date(s))} – ${fullFmt.format(Date(e))}"
            else ->
                "${fullFmt.format(Date(s))} – ${fullFmt.format(Date(e))}"
        }
    }

    fun exportAndShareReport(
        context: Context,
        pengaturan: PengaturanToko,
        periodLabel: String,
        summary: FinancialSummary,
        productProfits: List<ProductProfitStat>,
        transaksiList: List<TransaksiWithDetails>,
        pengeluaranList: List<PengeluaranKas>,
        wasteList: List<LogWaste>,
        monthlyRecap: MonthlyCashFlowRecap,
        periodRange: Pair<Long, Long>? = null
    ): Result<File> {
        return try {
            val pdfFile = generateReportPdfFile(
                context = context,
                pengaturan = pengaturan,
                periodLabel = periodLabel,
                summary = summary,
                productProfits = productProfits,
                transaksiList = transaksiList,
                pengeluaranList = pengeluaranList,
                wasteList = wasteList,
                monthlyRecap = monthlyRecap,
                periodRange = periodRange
            )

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

    fun generateReportPdfFile(
        context: Context,
        pengaturan: PengaturanToko,
        periodLabel: String,
        summary: FinancialSummary,
        productProfits: List<ProductProfitStat>,
        transaksiList: List<TransaksiWithDetails>,
        pengeluaranList: List<PengeluaranKas>,
        wasteList: List<LogWaste>,
        monthlyRecap: MonthlyCashFlowRecap,
        periodRange: Pair<Long, Long>? = null,
        generatedAtMillis: Long = System.currentTimeMillis()
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply {
            if (!exists()) mkdirs()
        }
        val safeStoreName = pengaturan.namaToko
            .trim()
            .ifBlank { "Qilo" }
            .replace(Regex("[^A-Za-z0-9_-]+"), "_")
            .trim('_')
            .ifBlank { "Qilo" }

        val fileName = if (periodRange != null) {
            val dayFmt = SimpleDateFormat("yyyy_MM_dd", Locale.US)
            val startStr = dayFmt.format(Date(minOf(periodRange.first, periodRange.second)))
            val endStr = dayFmt.format(Date(maxOf(periodRange.first, periodRange.second)))
            "Laporan_${safeStoreName}_${startStr}_sd_${endStr}.pdf"
        } else {
            val fileStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(generatedAtMillis))
            "Laporan_${safeStoreName}_$fileStamp.pdf"
        }
        val pdfFile = File(exportDir, fileName)

        val storeName = pengaturan.namaToko.trim().ifBlank { "QILO" }

        // Pass 1: hitung total halaman akurat untuk footer "Halaman X dari Y"
        val totalPages = calculatePageCount(
            pengaturan = pengaturan,
            periodLabel = periodLabel,
            summary = summary,
            productProfits = productProfits,
            transaksiList = transaksiList,
            pengeluaranList = pengeluaranList,
            wasteList = wasteList,
            monthlyRecap = monthlyRecap,
            generatedAtMillis = generatedAtMillis
        )

        // Pass 2: render sebenarnya ke PdfDocument
        val document = PdfDocument()
        try {
            val writer = ReportPdfWriter(
                document = document,
                storeName = storeName,
                generatedAtMillis = generatedAtMillis,
                totalPages = totalPages
            )
            writeAllSections(
                writer = writer,
                pengaturan = pengaturan,
                periodLabel = periodLabel,
                summary = summary,
                productProfits = productProfits,
                transaksiList = transaksiList,
                pengeluaranList = pengeluaranList,
                wasteList = wasteList,
                monthlyRecap = monthlyRecap
            )
            writer.finishAndGetPageCount()

            FileOutputStream(pdfFile).use { fos ->
                document.writeTo(fos)
            }
        } finally {
            document.close()
        }

        return pdfFile
    }

    internal fun calculatePageCount(
        pengaturan: PengaturanToko,
        periodLabel: String,
        summary: FinancialSummary,
        productProfits: List<ProductProfitStat>,
        transaksiList: List<TransaksiWithDetails>,
        pengeluaranList: List<PengeluaranKas>,
        wasteList: List<LogWaste>,
        monthlyRecap: MonthlyCashFlowRecap,
        generatedAtMillis: Long = System.currentTimeMillis()
    ): Int {
        val storeName = pengaturan.namaToko.trim().ifBlank { "QILO" }
        val dryRunWriter = ReportPdfWriter(
            document = null,
            storeName = storeName,
            generatedAtMillis = generatedAtMillis,
            totalPages = 1
        )
        writeAllSections(
            writer = dryRunWriter,
            pengaturan = pengaturan,
            periodLabel = periodLabel,
            summary = summary,
            productProfits = productProfits,
            transaksiList = transaksiList,
            pengeluaranList = pengeluaranList,
            wasteList = wasteList,
            monthlyRecap = monthlyRecap
        )
        return dryRunWriter.finishAndGetPageCount().coerceAtLeast(1)
    }

    private fun writeAllSections(
        writer: ReportPdfWriter,
        pengaturan: PengaturanToko,
        periodLabel: String,
        summary: FinancialSummary,
        productProfits: List<ProductProfitStat>,
        transaksiList: List<TransaksiWithDetails>,
        pengeluaranList: List<PengeluaranKas>,
        wasteList: List<LogWaste>,
        monthlyRecap: MonthlyCashFlowRecap
    ) {
        writer.writeHeader(pengaturan, periodLabel)
        writer.writeSummarySection(summary, transaksiList)
        writer.writePaymentAndReconciliationSection(summary, transaksiList)
        writer.writePengeluaranSection(pengeluaranList)
        writer.writeProductProfitSection(productProfits)
        writer.writeMonthlyRecapAndNetTotalSection(monthlyRecap)
        writer.writeTransaksiSection(transaksiList)
        if (wasteList.isNotEmpty()) {
            writer.writeWasteSection(wasteList)
        }
    }

    private enum class CellAlign {
        LEFT, CENTER, RIGHT
    }

    private data class TableColumn(
        val title: String,
        val width: Float,
        val headerAlign: CellAlign = CellAlign.LEFT,
        val cellAlign: CellAlign = CellAlign.LEFT
    )

    private data class TableCell(
        val text: String,
        val bold: Boolean = false,
        val align: CellAlign? = null,
        val color: Int? = null
    )

    private class ReportPdfWriter(
        private val document: PdfDocument?,
        private val storeName: String,
        private val generatedAtMillis: Long,
        private val totalPages: Int
    ) {
        private val isDryRun = document == null
        private var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        private var canvas: Canvas = Canvas()
        private var y = MARGIN_TOP

        private val colorNavyHeader = Color.parseColor("#1E293B")
        private val colorInkPrimary = Color.parseColor("#0F172A")
        private val colorInkBody = Color.parseColor("#1E293B")
        private val colorInkMuted = Color.parseColor("#475569")
        private val colorFooterLeft = Color.parseColor("#64748B")
        private val colorRowStripe = Color.parseColor("#F8FAFC")
        private val colorRowTotal = Color.parseColor("#F1F5F9")
        private val colorBorder = Color.parseColor("#CBD5E1")

        private val printedStamp: String = SimpleDateFormat("dd MMM yyyy, HH.mm", indonesiaLocale)
            .format(Date(generatedAtMillis))
        private val shortDateTimeFmt = SimpleDateFormat("dd/MM/yy, HH.mm", indonesiaLocale)

        private val storeTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInkPrimary
            textSize = 16.5f
            typeface = Typeface.DEFAULT_BOLD
        }
        private val headerReportTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInkPrimary
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.RIGHT
        }
        private val headerMetaLeftPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInkMuted
            textSize = 8.5f
        }
        private val headerMetaRightPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInkMuted
            textSize = 8.5f
            textAlign = Paint.Align.RIGHT
        }
        private val sectionHeadingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInkPrimary
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
        }
        private val tableHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.2f
            typeface = Typeface.DEFAULT_BOLD
        }
        private val cellRegularPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInkBody
            textSize = 8.0f
            typeface = Typeface.DEFAULT
        }
        private val cellBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInkPrimary
            textSize = 8.0f
            typeface = Typeface.DEFAULT_BOLD
        }
        private val captionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInkMuted
            textSize = 7.8f
        }
        private val footerLeftPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorFooterLeft
            textSize = 7.8f
        }
        private val footerRightPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInkMuted
            textSize = 7.8f
            textAlign = Paint.Align.RIGHT
        }

        private val dividerPaint = Paint().apply {
            color = colorBorder
            strokeWidth = 0.8f
            style = Paint.Style.STROKE
        }
        private val tableGridPaint = Paint().apply {
            color = colorBorder
            strokeWidth = 0.65f
            style = Paint.Style.STROKE
        }
        private val headerFillPaint = Paint().apply {
            color = colorNavyHeader
            style = Paint.Style.FILL
        }
        private val whiteFillPaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        private val stripeFillPaint = Paint().apply {
            color = colorRowStripe
            style = Paint.Style.FILL
        }
        private val totalFillPaint = Paint().apply {
            color = colorRowTotal
            style = Paint.Style.FILL
        }

        init {
            startNewPage()
        }

        private fun startNewPage() {
            currentPage?.let {
                drawPageFooter()
                document?.finishPage(it)
            }
            pageNumber++
            if (document != null) {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                currentPage = document.startPage(pageInfo)
                canvas = currentPage!!.canvas
                canvas.drawColor(Color.WHITE)
            } else {
                canvas = Canvas()
            }
            y = MARGIN_TOP
        }

        fun finishAndGetPageCount(): Int {
            currentPage?.let {
                drawPageFooter()
                document?.finishPage(it)
            }
            currentPage = null
            return pageNumber
        }

        private fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                startNewPage()
            }
        }

        private fun drawPageFooter() {
            if (isDryRun) return
            val lineY = PAGE_HEIGHT - 32f
            val textY = PAGE_HEIGHT - 19f
            canvas.drawLine(MARGIN_X, lineY, PAGE_WIDTH - MARGIN_X, lineY, dividerPaint)
            canvas.drawText(
                "$storeName · Laporan Keuangan & Penjualan",
                MARGIN_X,
                textY,
                footerLeftPaint
            )
            canvas.drawText(
                "Dicetak dari $printedStamp | Halaman $pageNumber dari $totalPages",
                PAGE_WIDTH - MARGIN_X,
                textY,
                footerRightPaint
            )
        }

        fun writeHeader(pengaturan: PengaturanToko, periodLabel: String) {
            val rightX = PAGE_WIDTH - MARGIN_X
            val addressLine = listOf(
                pengaturan.alamatDanTelepon.trim(),
                pengaturan.nomorHp.trim()
            ).filter { it.isNotBlank() }.joinToString(" • ")

            val leftMaxWidth = 285
            val addressLayout = if (addressLine.isNotBlank()) {
                StaticLayout.Builder
                    .obtain(addressLine, 0, addressLine.length, headerMetaLeftPaint, leftMaxWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(1.5f, 1f)
                    .build()
            } else {
                null
            }

            if (!isDryRun) {
                canvas.drawText(storeName, MARGIN_X, y + 12f, storeTitlePaint)
                canvas.drawText("LAPORAN KEUANGAN & PENJUALAN", rightX, y + 11f, headerReportTitlePaint)
                canvas.drawText("Periode: $periodLabel", rightX, y + 24f, headerMetaRightPaint)
                canvas.drawText("Dicetak: $printedStamp", rightX, y + 36f, headerMetaRightPaint)

                if (addressLayout != null) {
                    canvas.save()
                    canvas.translate(MARGIN_X, y + 19f)
                    addressLayout.draw(canvas)
                    canvas.restore()
                }
            }

            val leftHeight = 19f + (addressLayout?.height?.toFloat() ?: 0f)
            val rightHeight = 40f
            y += maxOf(leftHeight, rightHeight) + 10f
            if (!isDryRun) {
                canvas.drawLine(MARGIN_X, y, rightX, y, dividerPaint)
            }
            y += 18f
        }

        fun writeSummarySection(
            summary: FinancialSummary,
            transaksiList: List<TransaksiWithDetails>
        ) {
            val activeTransaksi = transaksiList.filter { !it.transaksi.isVoid }
            val totalTransaksi = if (activeTransaksi.isNotEmpty() || transaksiList.isNotEmpty()) {
                activeTransaksi.size
            } else {
                summary.jumlahTransaksi
            }
            val penjualanKotor = if (activeTransaksi.isNotEmpty()) {
                activeTransaksi.sumOf { it.transaksi.subtotal }
            } else {
                summary.omzetKotor
            }
            val totalDiskon = activeTransaksi.sumOf { it.transaksi.diskonRupiah }
            val omzetBersih = summary.omzetKotor
            val totalHpp = summary.hppTerpakai
            val labaKotor = summary.labaKotor
            val grossMargin = if (omzetBersih > 0L) (labaKotor * 100.0 / omzetBersih) else 0.0
            val totalPengeluaran = summary.totalKasKecil
            val pengeluaranCash = summary.totalKasKecilCash
            val pengeluaranQris = summary.totalKasKecilQris
            val nilaiWaste = summary.nilaiWaste
            val labaBersih = summary.keuntunganBersih
            val netMargin = if (omzetBersih > 0L) (labaBersih * 100.0 / omzetBersih) else 0.0

            val cols = listOf(
                TableColumn("Komponen Laporan Keuangan", 343f, CellAlign.LEFT, CellAlign.LEFT),
                TableColumn("Nilai", 180f, CellAlign.LEFT, CellAlign.RIGHT)
            )

            val rows = buildList {
                add(false to listOf(TableCell("Total Transaksi (Struk Lunas)"), TableCell("$totalTransaksi transaksi")))
                add(false to listOf(TableCell("Penjualan Kotor / Subtotal (Sebelum Diskon)"), TableCell(CurrencyFormatter.formatRupiah(penjualanKotor))))
                add(false to listOf(TableCell("Total Diskon Diberikan"), TableCell(formatNegativeExpense(totalDiskon))))
                add(false to listOf(TableCell("Omzet Bersih (Setelah Diskon)", bold = true), TableCell(CurrencyFormatter.formatRupiah(omzetBersih), bold = true)))
                add(false to listOf(TableCell("Total HPP (Modal Bahan Baku)"), TableCell(formatNegativeExpense(totalHpp))))
                add(false to listOf(TableCell("Laba Kotor (Margin ${formatPercent(grossMargin)})", bold = true), TableCell(CurrencyFormatter.formatRupiah(labaKotor), bold = true)))
                add(false to listOf(TableCell("Total Pengeluaran Kas"), TableCell(formatNegativeExpense(totalPengeluaran))))
                add(false to listOf(TableCell("   • Pengeluaran Cash (Tunai)"), TableCell(formatNegativeExpense(pengeluaranCash))))
                add(false to listOf(TableCell("   • Pengeluaran QRIS"), TableCell(formatNegativeExpense(pengeluaranQris))))
                if (nilaiWaste > 0L) {
                    add(false to listOf(TableCell("Total Waste / Bahan Rusak"), TableCell(formatNegativeExpense(nilaiWaste))))
                }
                add(true to listOf(TableCell("LABA BERSIH (Margin ${formatPercent(netMargin)})", bold = true), TableCell(CurrencyFormatter.formatRupiah(labaBersih), bold = true)))
            }

            ensureSpace(16f + 22f + (rows.size * 20f))
            drawSectionHeading("1. RINGKASAN KEUANGAN UTAMA")
            drawTableHeader(cols, headerHeight = 23f)
            rows.forEachIndexed { idx, (isTotalRow, cells) ->
                drawTableRow(
                    columns = cols,
                    cells = cells,
                    minRowHeight = 20.5f,
                    rowIndex = idx,
                    isTotalRow = isTotalRow,
                    onPageBreak = { drawTableHeader(cols, headerHeight = 23f) }
                )
            }
            y += 16f
        }

        fun writePaymentAndReconciliationSection(
            summary: FinancialSummary,
            transaksiList: List<TransaksiWithDetails>
        ) {
            val activeTransaksi = transaksiList.filter { !it.transaksi.isVoid }

            val tunaiAmount: Long
            val qrisAmount: Long
            val transferAmount: Long
            val tunaiCount: Int
            val qrisCount: Int
            val transferCount: Int
            val totalTxCount: Int

            if (activeTransaksi.isNotEmpty()) {
                tunaiCount = activeTransaksi.count { it.transaksi.effectiveTunai() > 0L }
                tunaiAmount = activeTransaksi.sumOf { it.transaksi.effectiveTunai() }

                val transferList = activeTransaksi.filter {
                    it.transaksi.metodePembayaran.equals("Transfer", ignoreCase = true)
                }
                transferCount = transferList.size
                transferAmount = transferList.sumOf { it.transaksi.effectiveQris() }

                val qrisList = activeTransaksi.filter {
                    !it.transaksi.metodePembayaran.equals("Transfer", ignoreCase = true) &&
                        it.transaksi.effectiveQris() > 0L
                }
                qrisCount = qrisList.size
                qrisAmount = qrisList.sumOf { it.transaksi.effectiveQris() }
                totalTxCount = activeTransaksi.size
            } else {
                tunaiAmount = summary.omzetTunai
                qrisAmount = summary.omzetQris
                transferAmount = 0L
                tunaiCount = if (tunaiAmount > 0L) summary.jumlahTransaksi else 0
                qrisCount = if (qrisAmount > 0L && tunaiAmount == 0L) summary.jumlahTransaksi else 0
                transferCount = 0
                totalTxCount = summary.jumlahTransaksi
            }

            val totalPemasukan = tunaiAmount + qrisAmount + transferAmount
            fun portion(amount: Long): String = if (totalPemasukan > 0L) {
                formatPercent(amount * 100.0 / totalPemasukan)
            } else {
                "0.0%"
            }

            val paymentCols = listOf(
                TableColumn("Metode Pembayaran", 213f, CellAlign.LEFT, CellAlign.LEFT),
                TableColumn("Jumlah Transaksi", 105f, CellAlign.LEFT, CellAlign.RIGHT),
                TableColumn("Total Pemasukan", 125f, CellAlign.LEFT, CellAlign.RIGHT),
                TableColumn("Porsi", 80f, CellAlign.LEFT, CellAlign.RIGHT)
            )
            val paymentRows = listOf(
                false to listOf(
                    TableCell("Tunai / Cash"),
                    TableCell("$tunaiCount trx"),
                    TableCell(CurrencyFormatter.formatRupiah(tunaiAmount)),
                    TableCell(portion(tunaiAmount))
                ),
                false to listOf(
                    TableCell("QRIS"),
                    TableCell("$qrisCount trx"),
                    TableCell(CurrencyFormatter.formatRupiah(qrisAmount)),
                    TableCell(portion(qrisAmount))
                ),
                false to listOf(
                    TableCell("Transfer"),
                    TableCell("$transferCount trx"),
                    TableCell(CurrencyFormatter.formatRupiah(transferAmount)),
                    TableCell(portion(transferAmount))
                ),
                true to listOf(
                    TableCell("Total Pemasukan", bold = true),
                    TableCell("$totalTxCount trx", bold = true),
                    TableCell(CurrencyFormatter.formatRupiah(totalPemasukan), bold = true),
                    TableCell(if (totalPemasukan > 0L) "100.0%" else "0.0%", bold = true)
                )
            )

            val nonCashIn = qrisAmount + transferAmount
            val saldoCash = tunaiAmount - summary.totalKasKecilCash
            val saldoQris = nonCashIn - summary.totalKasKecilQris

            val reconCols = listOf(
                TableColumn("Rekonsiliasi Saldo Sumber Dana", 213f, CellAlign.LEFT, CellAlign.LEFT),
                TableColumn("Pemasukan", 105f, CellAlign.LEFT, CellAlign.RIGHT),
                TableColumn("Pengeluaran", 105f, CellAlign.LEFT, CellAlign.RIGHT),
                TableColumn("Saldo Akhir", 100f, CellAlign.LEFT, CellAlign.RIGHT)
            )
            val reconRows = listOf(
                listOf(
                    TableCell("Saldo Akhir Laci Kas Tunai (Cash)", bold = true),
                    TableCell(CurrencyFormatter.formatRupiah(tunaiAmount)),
                    TableCell(formatNegativeExpense(summary.totalKasKecilCash)),
                    TableCell(CurrencyFormatter.formatRupiah(saldoCash), bold = true)
                ),
                listOf(
                    TableCell("Saldo Akhir QRIS", bold = true),
                    TableCell(CurrencyFormatter.formatRupiah(nonCashIn)),
                    TableCell(formatNegativeExpense(summary.totalKasKecilQris)),
                    TableCell(CurrencyFormatter.formatRupiah(saldoQris), bold = true)
                )
            )

            ensureSpace(16f + 23f + (4 * 20.5f) + 10f + 23f + (2 * 20.5f))
            drawSectionHeading("2. RINCIAN METODE PEMBAYARAN & REKONSILIASI SALDO")
            drawTableHeader(paymentCols, headerHeight = 23f)
            paymentRows.forEachIndexed { idx, (isTotalRow, cells) ->
                drawTableRow(
                    columns = paymentCols,
                    cells = cells,
                    minRowHeight = 20.5f,
                    rowIndex = idx,
                    isTotalRow = isTotalRow,
                    onPageBreak = { drawTableHeader(paymentCols, headerHeight = 23f) }
                )
            }

            y += 10f

            ensureSpace(23f + 42f)
            drawTableHeader(reconCols, headerHeight = 23f)
            reconRows.forEachIndexed { idx, cells ->
                drawTableRow(
                    columns = reconCols,
                    cells = cells,
                    minRowHeight = 20.5f,
                    rowIndex = idx,
                    isTotalRow = false,
                    onPageBreak = { drawTableHeader(reconCols, headerHeight = 23f) }
                )
            }
            y += 16f
        }

        fun writePengeluaranSection(pengeluaranList: List<PengeluaranKas>) {
            val cols = listOf(
                TableColumn("Waktu", 90f, CellAlign.LEFT, CellAlign.LEFT),
                TableColumn("Keterangan Pengeluaran", 253f, CellAlign.LEFT, CellAlign.LEFT),
                TableColumn("Sumber Dana", 85f, CellAlign.LEFT, CellAlign.LEFT),
                TableColumn("Nominal", 95f, CellAlign.LEFT, CellAlign.RIGHT)
            )
            val totalCash = pengeluaranList
                .filter { !it.metodePembayaran.equals("QRIS", ignoreCase = true) }
                .sumOf { it.nominal }
            val totalQris = pengeluaranList
                .filter { it.metodePembayaran.equals("QRIS", ignoreCase = true) }
                .sumOf { it.nominal }
            val totalAll = totalCash + totalQris

            ensureSpace(16f + 23f + 42f)
            drawSectionHeading("3. RINCIAN PENGELUARAN KAS (${pengeluaranList.size} Catatan)")
            drawTableHeader(cols, headerHeight = 23f)

            if (pengeluaranList.isEmpty()) {
                drawTableRow(
                    columns = cols,
                    cells = listOf(
                        TableCell("-"),
                        TableCell("Belum ada pengeluaran kas pada periode ini"),
                        TableCell("-"),
                        TableCell("Rp 0")
                    ),
                    minRowHeight = 20.5f,
                    rowIndex = 0,
                    isTotalRow = false,
                    onPageBreak = { drawTableHeader(cols, headerHeight = 23f) }
                )
            } else {
                pengeluaranList.forEachIndexed { idx, p ->
                    val sumber = if (p.metodePembayaran.equals("QRIS", ignoreCase = true)) "QRIS" else "Cash"
                    drawTableRow(
                        columns = cols,
                        cells = listOf(
                            TableCell(shortDateTimeFmt.format(Date(p.waktu))),
                            TableCell(p.keterangan.replace("\n", " ").trim()),
                            TableCell(sumber),
                            TableCell(formatNegativeExpense(p.nominal))
                        ),
                        minRowHeight = 20.5f,
                        rowIndex = idx,
                        isTotalRow = false,
                        onPageBreak = { drawTableHeader(cols, headerHeight = 23f) }
                    )
                }
            }

            drawTableRow(
                columns = cols,
                cells = listOf(
                    TableCell("Total (${pengeluaranList.size})", bold = true),
                    TableCell(
                        "Cash: ${CurrencyFormatter.formatRupiah(totalCash)} · QRIS: ${CurrencyFormatter.formatRupiah(totalQris)}",
                        bold = true
                    ),
                    TableCell("", bold = true),
                    TableCell(formatNegativeExpense(totalAll), bold = true)
                ),
                minRowHeight = 21.5f,
                rowIndex = pengeluaranList.size,
                isTotalRow = true,
                onPageBreak = { drawTableHeader(cols, headerHeight = 23f) }
            )
            y += 16f
        }

        fun writeProductProfitSection(products: List<ProductProfitStat>) {
            val sortedProducts = products.sortedWith(
                compareByDescending<ProductProfitStat> { it.qtyTerjual }
                    .thenByDescending { it.totalPenjualan }
                    .thenByDescending { it.laba }
            )
            val cols = listOf(
                TableColumn("No.", 36f, CellAlign.CENTER, CellAlign.CENTER),
                TableColumn("Nama Menu", 227f, CellAlign.LEFT, CellAlign.LEFT),
                TableColumn("Qty Terjual", 75f, CellAlign.LEFT, CellAlign.RIGHT),
                TableColumn("Total Omzet", 92f, CellAlign.LEFT, CellAlign.RIGHT),
                TableColumn("Kontribusi Profit", 93f, CellAlign.LEFT, CellAlign.RIGHT)
            )

            ensureSpace(16f + 23f + 42f)
            drawSectionHeading("4. RINGKASAN PRODUK TERLARIS (${sortedProducts.size} Menu)")
            drawTableHeader(cols, headerHeight = 23f)

            if (sortedProducts.isEmpty()) {
                drawTableRow(
                    columns = cols,
                    cells = listOf(
                        TableCell("-"),
                        TableCell("Belum ada penjualan produk pada periode ini"),
                        TableCell("0 pcs"),
                        TableCell("Rp 0"),
                        TableCell("Rp 0")
                    ),
                    minRowHeight = 20.5f,
                    rowIndex = 0,
                    isTotalRow = false,
                    onPageBreak = { drawTableHeader(cols, headerHeight = 23f) }
                )
            } else {
                sortedProducts.forEachIndexed { idx, item ->
                    val displayName = if (item.kategori.isNotBlank()) {
                        "${item.namaMenu} (${item.kategori})"
                    } else {
                        item.namaMenu
                    }
                    drawTableRow(
                        columns = cols,
                        cells = listOf(
                            TableCell("${idx + 1}"),
                            TableCell(displayName),
                            TableCell("${item.qtyTerjual} pcs"),
                            TableCell(CurrencyFormatter.formatRupiah(item.totalPenjualan)),
                            TableCell(CurrencyFormatter.formatRupiah(item.laba))
                        ),
                        minRowHeight = 20.5f,
                        rowIndex = idx,
                        isTotalRow = false,
                        onPageBreak = { drawTableHeader(cols, headerHeight = 23f) }
                    )
                }
            }

            val totalQty = sortedProducts.sumOf { it.qtyTerjual }
            val totalOmzet = sortedProducts.sumOf { it.totalPenjualan }
            val totalProfit = sortedProducts.sumOf { it.laba }
            drawTableRow(
                columns = cols,
                cells = listOf(
                    TableCell(""),
                    TableCell("Total (${sortedProducts.size} menu)", bold = true),
                    TableCell("$totalQty pcs", bold = true),
                    TableCell(CurrencyFormatter.formatRupiah(totalOmzet), bold = true),
                    TableCell(CurrencyFormatter.formatRupiah(totalProfit), bold = true)
                ),
                minRowHeight = 21.5f,
                rowIndex = sortedProducts.size,
                isTotalRow = true,
                onPageBreak = { drawTableHeader(cols, headerHeight = 23f) }
            )
            y += 16f
        }

        fun writeMonthlyRecapAndNetTotalSection(recap: MonthlyCashFlowRecap) {
            val cols = listOf(
                TableColumn("TGL", 44f, CellAlign.CENTER, CellAlign.CENTER),
                TableColumn("TUNAI", 74f, CellAlign.CENTER, CellAlign.RIGHT),
                TableColumn("QRIS", 68f, CellAlign.CENTER, CellAlign.RIGHT),
                TableColumn("CASH OUT", 74f, CellAlign.CENTER, CellAlign.RIGHT),
                TableColumn("QRIS OUT", 68f, CellAlign.CENTER, CellAlign.RIGHT),
                TableColumn("TOTAL", 78f, CellAlign.CENTER, CellAlign.RIGHT),
                TableColumn("CATATAN", 117f, CellAlign.CENTER, CellAlign.LEFT)
            )

            ensureSpace(16f + 22f + 36f)
            drawSectionHeading("5. REKAP BULANAN ${recap.monthYearTitle}")
            drawTableHeader(cols, headerHeight = 22f)

            recap.rows.forEachIndexed { idx, row ->
                drawTableRow(
                    columns = cols,
                    cells = listOf(
                        TableCell(row.dayOfMonth.toString()),
                        TableCell(CurrencyFormatter.formatRupiah(row.tunai)),
                        TableCell(CurrencyFormatter.formatRupiah(row.qris)),
                        TableCell(CurrencyFormatter.formatRupiah(row.kasKecilCash)),
                        TableCell(CurrencyFormatter.formatRupiah(row.kasKecilQris)),
                        TableCell(CurrencyFormatter.formatRupiah(row.total), bold = true),
                        TableCell(row.catatan)
                    ),
                    minRowHeight = 18.2f,
                    rowIndex = idx,
                    isTotalRow = false,
                    fontSize = 7.6f,
                    verticalPadding = 3.5f,
                    onPageBreak = { drawTableHeader(cols, headerHeight = 22f) }
                )
            }

            drawTableRow(
                columns = cols,
                cells = listOf(
                    TableCell("TOTAL", bold = true),
                    TableCell(CurrencyFormatter.formatRupiah(recap.totalTunai), bold = true),
                    TableCell(CurrencyFormatter.formatRupiah(recap.totalQris), bold = true),
                    TableCell(CurrencyFormatter.formatRupiah(recap.totalKasKecilCash), bold = true),
                    TableCell(CurrencyFormatter.formatRupiah(recap.totalKasKecilQris), bold = true),
                    TableCell(CurrencyFormatter.formatRupiah(recap.grandTotal), bold = true),
                    TableCell("", bold = true)
                ),
                minRowHeight = 21f,
                rowIndex = recap.rows.size,
                isTotalRow = true,
                fontSize = 7.6f,
                onPageBreak = { drawTableHeader(cols, headerHeight = 22f) }
            )
            y += 16f

            // TOTAL AKHIR BERSIH
            val netCash = recap.totalTunai - recap.totalKasKecilCash
            val netQris = recap.totalQris - recap.totalKasKecilQris
            val netTotal = netCash + netQris

            val netColWidth = CONTENT_WIDTH / 3f
            val netCols = listOf(
                TableColumn("CASH", netColWidth, CellAlign.CENTER, CellAlign.CENTER),
                TableColumn("QRIS", netColWidth, CellAlign.CENTER, CellAlign.CENTER),
                TableColumn("TOTAL", CONTENT_WIDTH - (netColWidth * 2f), CellAlign.CENTER, CellAlign.CENTER)
            )
            ensureSpace(16f + 23f + 26f + 16f)
            drawSectionHeading("TOTAL AKHIR BERSIH")
            drawTableHeader(netCols, headerHeight = 23f)
            drawTableRow(
                columns = netCols,
                cells = listOf(
                    TableCell(CurrencyFormatter.formatRupiah(netCash), bold = true),
                    TableCell(CurrencyFormatter.formatRupiah(netQris), bold = true),
                    TableCell(CurrencyFormatter.formatRupiah(netTotal), bold = true)
                ),
                minRowHeight = 25f,
                rowIndex = 0,
                isTotalRow = false,
                fontSize = 9.2f,
                onPageBreak = { drawTableHeader(netCols, headerHeight = 23f) }
            )
            y += 10f
            if (!isDryRun) {
                canvas.drawText(
                    "Ket: CASH = Tunai - Cash Out | QRIS = QRIS - QRIS Out | TOTAL = Cash + QRIS",
                    MARGIN_X,
                    y,
                    captionPaint
                )
            }
            y += 16f
        }

        fun writeTransaksiSection(transaksiList: List<TransaksiWithDetails>) {
            val lunasCount = transaksiList.count { !it.transaksi.isVoid }
            val voidCount = transaksiList.count { it.transaksi.isVoid }
            val headingSuffix = if (voidCount > 0) {
                "($lunasCount Lunas, $voidCount Void)"
            } else {
                "($lunasCount Lunas)"
            }

            // Total width = 523f
            val cols = listOf(
                TableColumn("No. Order", 82f, CellAlign.LEFT, CellAlign.LEFT),
                TableColumn("Waktu", 72f, CellAlign.LEFT, CellAlign.LEFT),
                TableColumn("Kasir", 50f, CellAlign.LEFT, CellAlign.LEFT),
                TableColumn("Metode", 46f, CellAlign.LEFT, CellAlign.LEFT),
                TableColumn("Subtotal", 68f, CellAlign.LEFT, CellAlign.RIGHT),
                TableColumn("Diskon", 58f, CellAlign.LEFT, CellAlign.RIGHT),
                TableColumn("Total Bayar", 74f, CellAlign.LEFT, CellAlign.RIGHT),
                TableColumn("Profit", 73f, CellAlign.LEFT, CellAlign.RIGHT)
            )

            ensureSpace(16f + 23f + 44f)
            drawSectionHeading("6. RINCIAN DAFTAR TRANSAKSI $headingSuffix")
            drawTableHeader(cols, headerHeight = 23f)

            val activeTransaksi = transaksiList.filter { !it.transaksi.isVoid }
            if (transaksiList.isEmpty()) {
                drawTableRow(
                    columns = cols,
                    cells = listOf(
                        TableCell("-"),
                        TableCell("-"),
                        TableCell("-"),
                        TableCell("-"),
                        TableCell("Rp 0"),
                        TableCell("-"),
                        TableCell("Rp 0", bold = true),
                        TableCell("Rp 0")
                    ),
                    minRowHeight = 20.5f,
                    rowIndex = 0,
                    isTotalRow = false,
                    onPageBreak = { drawTableHeader(cols, headerHeight = 23f) }
                )
            } else {
                transaksiList.forEachIndexed { idx, twd ->
                    val t = twd.transaksi
                    val orderNo = if (t.isVoid) "[VOID] ${t.nomorStruk}" else t.nomorStruk
                    val kasir = t.namaKasir.ifBlank { "Pemilik" }
                    val metodeLabel = when {
                        t.isVoid -> "VOID"
                        t.metodePembayaran.equals("Tunai", ignoreCase = true) -> "Cash"
                        t.metodePembayaran.equals("Transfer", ignoreCase = true) -> "Transfer"
                        t.metodePembayaran.contains("+", ignoreCase = true) -> "Split"
                        t.metodePembayaran.contains("QRIS", ignoreCase = true) -> "QRIS"
                        else -> t.metodePembayaran
                    }
                    val subtotalStr = if (t.isVoid) "Rp 0" else CurrencyFormatter.formatRupiah(t.subtotal)
                    val diskonStr = when {
                        t.isVoid -> "-"
                        t.diskonRupiah > 0L -> "-${CurrencyFormatter.formatRupiah(t.diskonRupiah)}"
                        else -> "-"
                    }
                    val totalBayarStr = if (t.isVoid) "Rp 0" else CurrencyFormatter.formatRupiah(t.totalBayar)
                    val profitStr = if (t.isVoid) "Rp 0" else CurrencyFormatter.formatRupiah(t.effectiveProfit())

                    drawTableRow(
                        columns = cols,
                        cells = listOf(
                            TableCell(orderNo),
                            TableCell(shortDateTimeFmt.format(Date(t.waktuTransaksi))),
                            TableCell(kasir),
                            TableCell(metodeLabel),
                            TableCell(subtotalStr),
                            TableCell(diskonStr),
                            TableCell(totalBayarStr, bold = true),
                            TableCell(profitStr)
                        ),
                        minRowHeight = 21f,
                        rowIndex = idx,
                        isTotalRow = false,
                        fontSize = 7.6f,
                        verticalPadding = 4.5f,
                        onPageBreak = { drawTableHeader(cols, headerHeight = 23f) }
                    )
                }
            }

            val sumSubtotal = activeTransaksi.sumOf { it.transaksi.subtotal }
            val sumDiskon = activeTransaksi.sumOf { it.transaksi.diskonRupiah }
            val sumTotalBayar = activeTransaksi.sumOf { it.transaksi.totalBayar }
            val sumProfit = activeTransaksi.sumOf { it.transaksi.effectiveProfit() }

            drawTableRow(
                columns = cols,
                cells = listOf(
                    TableCell("Total ($lunasCount)", bold = true),
                    TableCell(""),
                    TableCell(""),
                    TableCell(""),
                    TableCell(CurrencyFormatter.formatRupiah(sumSubtotal), bold = true),
                    TableCell(if (sumDiskon > 0L) "-${CurrencyFormatter.formatRupiah(sumDiskon)}" else "-", bold = true),
                    TableCell(CurrencyFormatter.formatRupiah(sumTotalBayar), bold = true),
                    TableCell(CurrencyFormatter.formatRupiah(sumProfit), bold = true)
                ),
                minRowHeight = 22f,
                rowIndex = transaksiList.size,
                isTotalRow = true,
                fontSize = 7.6f,
                onPageBreak = { drawTableHeader(cols, headerHeight = 23f) }
            )
            y += 16f
        }

        fun writeWasteSection(wasteList: List<LogWaste>) {
            val cols = listOf(
                TableColumn("Waktu", 90f, CellAlign.LEFT, CellAlign.LEFT),
                TableColumn("Nama Bahan", 130f, CellAlign.LEFT, CellAlign.LEFT),
                TableColumn("Jumlah", 75f, CellAlign.LEFT, CellAlign.RIGHT),
                TableColumn("Alasan", 138f, CellAlign.LEFT, CellAlign.LEFT),
                TableColumn("Nilai Kerugian", 90f, CellAlign.LEFT, CellAlign.RIGHT)
            )
            ensureSpace(16f + 23f + 42f)
            drawSectionHeading("7. LOG WASTE / BAHAN RUSAK (${wasteList.size} Catatan)")
            drawTableHeader(cols, headerHeight = 23f)

            wasteList.forEachIndexed { idx, w ->
                drawTableRow(
                    columns = cols,
                    cells = listOf(
                        TableCell(shortDateTimeFmt.format(Date(w.waktu))),
                        TableCell(w.namaBahan),
                        TableCell("-${CurrencyFormatter.formatStok(w.jumlahRusak, w.satuan)}"),
                        TableCell(w.alasan),
                        TableCell(formatNegativeExpense(w.nilaiKerugianHpp))
                    ),
                    minRowHeight = 20.5f,
                    rowIndex = idx,
                    isTotalRow = false,
                    onPageBreak = { drawTableHeader(cols, headerHeight = 23f) }
                )
            }

            val totalLoss = wasteList.sumOf { it.nilaiKerugianHpp }
            drawTableRow(
                columns = cols,
                cells = listOf(
                    TableCell("Total (${wasteList.size})", bold = true),
                    TableCell(""),
                    TableCell(""),
                    TableCell(""),
                    TableCell(formatNegativeExpense(totalLoss), bold = true)
                ),
                minRowHeight = 21.5f,
                rowIndex = wasteList.size,
                isTotalRow = true,
                onPageBreak = { drawTableHeader(cols, headerHeight = 23f) }
            )
            y += 16f
        }

        private fun drawSectionHeading(title: String) {
            if (!isDryRun) {
                canvas.drawText(title, MARGIN_X, y + 10f, sectionHeadingPaint)
            }
            y += 16f
        }

        private fun drawTableHeader(columns: List<TableColumn>, headerHeight: Float) {
            if (!isDryRun) {
                var cursorX = MARGIN_X
                for (col in columns) {
                    val right = cursorX + col.width
                    canvas.drawRect(cursorX, y, right, y + headerHeight, headerFillPaint)
                    canvas.drawRect(cursorX, y, right, y + headerHeight, tableGridPaint)

                    val p = TextPaint(tableHeaderPaint)
                    val textY = y + (headerHeight / 2f) + 2.8f
                    when (col.headerAlign) {
                        CellAlign.LEFT -> {
                            p.textAlign = Paint.Align.LEFT
                            canvas.drawText(col.title, cursorX + 7f, textY, p)
                        }
                        CellAlign.CENTER -> {
                            p.textAlign = Paint.Align.CENTER
                            canvas.drawText(col.title, (cursorX + right) / 2f, textY, p)
                        }
                        CellAlign.RIGHT -> {
                            p.textAlign = Paint.Align.RIGHT
                            canvas.drawText(col.title, right - 7f, textY, p)
                        }
                    }
                    cursorX = right
                }
            }
            y += headerHeight
        }

        private fun drawTableRow(
            columns: List<TableColumn>,
            cells: List<TableCell>,
            minRowHeight: Float,
            rowIndex: Int,
            isTotalRow: Boolean,
            fontSize: Float = 8.0f,
            verticalPadding: Float = 5f,
            onPageBreak: () -> Unit
        ) {
            val horizontalPadding = 6f
            val layouts = ArrayList<StaticLayout?>(columns.size)
            var maxContentHeight = 0f

            for (i in columns.indices) {
                val cell = cells[i]
                val col = columns[i]
                if (cell.text.isEmpty()) {
                    layouts.add(null)
                    continue
                }
                val basePaint = if (cell.bold) cellBoldPaint else cellRegularPaint
                val paint = TextPaint(basePaint).apply {
                    this.textSize = fontSize
                    if (cell.color != null) color = cell.color
                }
                val align = cell.align ?: col.cellAlign
                val layoutAlignment = when (align) {
                    CellAlign.LEFT -> Layout.Alignment.ALIGN_NORMAL
                    CellAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
                    CellAlign.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                }
                val availableWidth = (col.width - (horizontalPadding * 2f)).roundToInt().coerceAtLeast(16)
                val staticLayout = StaticLayout.Builder
                    .obtain(cell.text, 0, cell.text.length, paint, availableWidth)
                    .setAlignment(layoutAlignment)
                    .setLineSpacing(1.2f, 1f)
                    .setIncludePad(false)
                    .build()
                layouts.add(staticLayout)
                maxContentHeight = maxOf(maxContentHeight, staticLayout.height.toFloat())
            }

            val rowHeight = maxOf(minRowHeight, maxContentHeight + (verticalPadding * 2f))
            if (y + rowHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                startNewPage()
                onPageBreak()
            }

            if (!isDryRun) {
                val bgPaint = when {
                    isTotalRow -> totalFillPaint
                    rowIndex % 2 == 1 -> stripeFillPaint
                    else -> whiteFillPaint
                }
                var cursorX = MARGIN_X
                for (i in columns.indices) {
                    val col = columns[i]
                    val right = cursorX + col.width
                    canvas.drawRect(cursorX, y, right, y + rowHeight, bgPaint)
                    canvas.drawRect(cursorX, y, right, y + rowHeight, tableGridPaint)

                    val layout = layouts[i]
                    if (layout != null) {
                        val topY = y + ((rowHeight - layout.height) / 2f)
                        canvas.save()
                        canvas.translate(cursorX + horizontalPadding, topY)
                        layout.draw(canvas)
                        canvas.restore()
                    }
                    cursorX = right
                }
            }
            y += rowHeight
        }

        private fun formatNegativeExpense(amount: Long): String {
            return if (amount <= 0L) {
                CurrencyFormatter.formatRupiah(0L)
            } else {
                "-${CurrencyFormatter.formatRupiah(amount)}"
            }
        }

        private fun formatPercent(percent: Double): String {
            return String.format(Locale.US, "%.1f%%", percent)
        }
    }
}
