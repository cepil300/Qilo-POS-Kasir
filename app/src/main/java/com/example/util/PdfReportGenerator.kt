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
 * Menghasilkan file PDF Laporan Keuangan KopiKasir (A4):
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
            val pdfFile = File(exportDir, "Laporan_KopiKasir_$fileStamp.pdf")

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
                    "Laporan Keuangan (${pengaturan.namaToko.ifBlank { "KopiKasir" }} - $periodLabel)"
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
            strokeWidth = 0.75f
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
                val kasirName = t.namaKasir.ifBlank { "Owner" }
                val itemsSummary = twd.details.joinToString(", ") { "${it.qty}x ${it.namaMenu}" }
                canvas.drawText("${t.nomorStruk} • ${CurrencyFormatter.formatDateTime(t.waktuTransaksi)}", MARGIN_X + 6f, y + 10f, boldBodyPaint)
                canvas.drawText(t.metodePembayaran, MARGIN_X + 250f, y + 10f, bodyPaint)
                canvas.drawText(CurrencyFormatter.formatRupiah(t.totalHpp), MARGIN_X + 365f, y + 10f, rightBodyPaint)
                canvas.drawText(CurrencyFormatter.formatRupiah(t.totalBayar), PAGE_WIDTH - MARGIN_X - 6f, y + 10f, rightBoldPaint)
                y += 13f
                canvas.drawText(ellipsize("Kasir: $kasirName • $itemsSummary", 72), MARGIN_X + 6f, y + 8f, mutedPaint)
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

            val titleCenteredPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            val headerWhitePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8.4f
                typeface = Typeface.DEFAULT_BOLD
            }
            val cellTglNormalPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = 8.6f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            val cellTglRedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8.6f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            val cellTunaiPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#15803D")
                textSize = 8.2f
                textAlign = Paint.Align.RIGHT
            }
            val cellQrisPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1D4ED8")
                textSize = 8.2f
                textAlign = Paint.Align.RIGHT
            }
            val cellCashOutPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DC2626")
                textSize = 8.2f
                textAlign = Paint.Align.RIGHT
            }
            val cellQrisOutPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#C2410C")
                textSize = 8.2f
                textAlign = Paint.Align.RIGHT
            }
            val cellNotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1F2937")
                textSize = 8.0f
            }

            fun drawRecapTitle(isContinuation: Boolean) {
                val titleText = if (isContinuation) {
                    "REKAP HARIAN ${recap.monthYearTitle} (LANJUTAN)"
                } else {
                    "REKAP HARIAN ${recap.monthYearTitle}"
                }
                canvas.drawText(titleText, PAGE_WIDTH / 2f, y + 13f, titleCenteredPaint)
                y += 24f
            }

            fun drawRecapHeaderRow() {
                val headerHeight = 23f
                val headers = listOf("TGL", "TUNAI", "QRIS", "CASH OUT", "QRIS OUT", "TOTAL", "CATATAN")
                val headerColors = intArrayOf(
                    Color.parseColor("#1D4ED8"), // TGL (Biru)
                    Color.parseColor("#1D4ED8"), // TUNAI (Biru)
                    Color.parseColor("#1D4ED8"), // QRIS (Biru)
                    Color.parseColor("#991B1B"), // CASH OUT (Merah tua)
                    Color.parseColor("#C2410C"), // QRIS OUT (Oranye merah tua)
                    Color.parseColor("#0F766E"), // TOTAL (Biru/Hijau tua)
                    Color.parseColor("#1D4ED8")  // CATATAN (Biru)
                )
                for (i in headers.indices) {
                    val left = colLefts[i]
                    val right = left + colWidths[i]
                    val fillPaint = Paint().apply {
                        color = headerColors[i]
                        style = Paint.Style.FILL
                    }
                    canvas.drawRect(left, y, right, y + headerHeight, fillPaint)
                    canvas.drawRect(left, y, right, y + headerHeight, gridBorderPaint)

                    val p = TextPaint(headerWhitePaint)
                    val textY = y + (headerHeight / 2f) + 3.0f
                    when (i) {
                        0 -> {
                            p.textAlign = Paint.Align.CENTER
                            canvas.drawText(headers[i], (left + right) / 2f, textY, p)
                        }
                        6 -> {
                            p.textAlign = Paint.Align.LEFT
                            canvas.drawText(headers[i], left + 5f, textY, p)
                        }
                        else -> {
                            p.textAlign = Paint.Align.RIGHT
                            canvas.drawText(headers[i], right - 4.5f, textY, p)
                        }
                    }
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
                val rowHeight = maxOf(19.5f, (noteLayout?.height?.toFloat() ?: 0f) + 7f)

                if (y + rowHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                    startNewPage()
                    drawRecapTitle(isContinuation = true)
                    drawRecapHeaderRow()
                }

                val whiteBgPaint = Paint().apply {
                    color = Color.WHITE
                    style = Paint.Style.FILL
                }
                val redTglBgPaint = Paint().apply {
                    color = Color.parseColor("#DC2626")
                    style = Paint.Style.FILL
                }

                for (i in 0 until 7) {
                    val left = colLefts[i]
                    val right = left + colWidths[i]
                    val bgPaint = if (i == 0 && row.isRedHighlight) redTglBgPaint else whiteBgPaint
                    canvas.drawRect(left, y, right, y + rowHeight, bgPaint)
                    canvas.drawRect(left, y, right, y + rowHeight, gridBorderPaint)
                }

                val baselineY = y + (rowHeight / 2f) + 3.0f

                // 1. TGL
                canvas.drawText(
                    row.dayOfMonth.toString(),
                    (colLefts[0] + colLefts[0] + colWidths[0]) / 2f,
                    baselineY,
                    if (row.isRedHighlight) cellTglRedPaint else cellTglNormalPaint
                )
                // 2. TUNAI
                canvas.drawText(
                    CurrencyFormatter.formatRupiahCompact(row.tunai),
                    colLefts[1] + colWidths[1] - 4.5f,
                    baselineY,
                    cellTunaiPaint
                )
                // 3. QRIS
                canvas.drawText(
                    CurrencyFormatter.formatRupiahCompact(row.qris),
                    colLefts[2] + colWidths[2] - 4.5f,
                    baselineY,
                    cellQrisPaint
                )
                // 4. CASH OUT (Kas Kecil Cash)
                canvas.drawText(
                    CurrencyFormatter.formatRupiahCompact(row.kasKecilCash),
                    colLefts[3] + colWidths[3] - 4.5f,
                    baselineY,
                    cellCashOutPaint
                )
                // 5. QRIS OUT (Kas Kecil QRIS)
                canvas.drawText(
                    CurrencyFormatter.formatRupiahCompact(row.kasKecilQris),
                    colLefts[4] + colWidths[4] - 4.5f,
                    baselineY,
                    cellQrisOutPaint
                )
                // 6. TOTAL
                val totalColor = when {
                    row.total < 0L -> Color.parseColor("#DC2626")
                    row.total > 0L -> Color.parseColor("#111827")
                    else -> Color.parseColor("#4B5563")
                }
                val cellTotalPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = totalColor
                    textSize = 8.3f
                    typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText(
                    CurrencyFormatter.formatRupiahCompact(row.total),
                    colLefts[5] + colWidths[5] - 4.5f,
                    baselineY,
                    cellTotalPaint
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

            val summaryBgColors = intArrayOf(
                Color.parseColor("#E5E7EB"), // TGL: Abu-abu muda
                Color.parseColor("#16A34A"), // TUNAI: Hijau
                Color.parseColor("#2563EB"), // QRIS: Biru
                Color.parseColor("#991B1B"), // CASH OUT: Merah tua
                Color.parseColor("#C2410C"), // QRIS OUT: Oranye merah tua
                Color.parseColor("#0F766E"), // TOTAL: Hijau/Biru tua tebal
                Color.parseColor("#E5E7EB")  // CATATAN: Abu-abu muda
            )
            val summaryTexts = listOf(
                "TOTAL",
                CurrencyFormatter.formatRupiahCompact(recap.totalTunai),
                CurrencyFormatter.formatRupiahCompact(recap.totalQris),
                CurrencyFormatter.formatRupiahCompact(recap.totalKasKecilCash),
                CurrencyFormatter.formatRupiahCompact(recap.totalKasKecilQris),
                CurrencyFormatter.formatRupiahCompact(recap.grandTotal),
                ""
            )

            for (i in 0 until 7) {
                val left = colLefts[i]
                val right = left + colWidths[i]
                val fillPaint = Paint().apply {
                    color = summaryBgColors[i]
                    style = Paint.Style.FILL
                }
                canvas.drawRect(left, y, right, y + summaryHeight, fillPaint)
                canvas.drawRect(left, y, right, y + summaryHeight, gridBorderPaint)

                val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = when (i) {
                        0 -> 7.8f
                        5 -> 8.5f
                        else -> 8.2f
                    }
                    typeface = Typeface.DEFAULT_BOLD
                    color = if (i == 0 || i == 6) Color.parseColor("#111827") else Color.WHITE
                }
                val textY = y + (summaryHeight / 2f) + 3.0f
                when (i) {
                    0 -> {
                        p.textAlign = Paint.Align.CENTER
                        canvas.drawText(summaryTexts[i], (left + right) / 2f, textY, p)
                    }
                    6 -> Unit
                    else -> {
                        p.textAlign = Paint.Align.RIGHT
                        canvas.drawText(summaryTexts[i], right - 4.5f, textY, p)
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
                drawRecapTitle(isContinuation = true)
            }

            val netTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = 9.5f
                typeface = Typeface.DEFAULT_BOLD
            }
            canvas.drawText("TOTAL AKHIR BERSIH", TABLE_MARGIN_X, y + 10f, netTitlePaint)
            y += 15f

            val totalTableWidth = colWidths.sum()
            val netColWidth = totalTableWidth / 3f
            val netHeaders = listOf("CASH", "QRIS", "TOTAL")
            val netHeaderColors = intArrayOf(
                Color.parseColor("#16A34A"), // CASH (Hijau)
                Color.parseColor("#2563EB"), // QRIS (Biru)
                Color.parseColor("#0F766E")  // TOTAL (Hijau/Biru tua)
            )
            val netHeaderHeight = 21f
            for (i in 0 until 3) {
                val left = TABLE_MARGIN_X + (i * netColWidth)
                val right = if (i == 2) TABLE_MARGIN_X + totalTableWidth else left + netColWidth
                val fillPaint = Paint().apply {
                    color = netHeaderColors[i]
                    style = Paint.Style.FILL
                }
                canvas.drawRect(left, y, right, y + netHeaderHeight, fillPaint)
                canvas.drawRect(left, y, right, y + netHeaderHeight, gridBorderPaint)

                val hp = TextPaint(headerWhitePaint).apply {
                    textSize = 9f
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
            val netValueBaseColors = intArrayOf(
                Color.parseColor("#15803D"),
                Color.parseColor("#1D4ED8"),
                Color.parseColor("#0F766E")
            )
            val netValueHeight = 25f
            for (i in 0 until 3) {
                val left = TABLE_MARGIN_X + (i * netColWidth)
                val right = if (i == 2) TABLE_MARGIN_X + totalTableWidth else left + netColWidth
                val bgPaint = Paint().apply {
                    color = if (i == 2) Color.parseColor("#F0FDFA") else Color.WHITE
                    style = Paint.Style.FILL
                }
                canvas.drawRect(left, y, right, y + netValueHeight, bgPaint)
                canvas.drawRect(left, y, right, y + netValueHeight, gridBorderPaint)

                val value = netValues[i]
                val vp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = if (i == 2) 10.5f else 9.8f
                    typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.CENTER
                    color = if (value < 0L) Color.parseColor("#DC2626") else netValueBaseColors[i]
                }
                canvas.drawText(
                    CurrencyFormatter.formatRupiahCompact(value),
                    (left + right) / 2f,
                    y + (netValueHeight / 2f) + 3.6f,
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
