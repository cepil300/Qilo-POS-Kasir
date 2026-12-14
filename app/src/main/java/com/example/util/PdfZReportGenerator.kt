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
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.ShiftKasir
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Menghasilkan file PDF laporan Z-Report (Tutup Shift) bergaya korporat bersih A4
 * berisi ringkasan omzet Tunai vs QRIS, kas awal, pengeluaran tunai, uang diharapkan,
 * uang fisik aktual, dan selisih kas laci, lalu membagikannya via ShareSheet.
 */
object PdfZReportGenerator {

    private const val PAGE_WIDTH = 595
    private const val MIN_PAGE_HEIGHT = 842
    private const val MARGIN_X = 40f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)

    private val colorInk = Color.parseColor("#18181B")
    private val colorMuted = Color.parseColor("#64748B")
    private val colorBorder = Color.parseColor("#CBD5E1")
    private val colorCardBg = Color.parseColor("#F8FAFC")
    private val colorEmerald = Color.parseColor("#0F766E")
    private val colorEmeraldSoft = Color.parseColor("#CCFBF1")
    private val colorRed = Color.parseColor("#B91C1C")
    private val colorRedSoft = Color.parseColor("#FEE2E2")
    private val colorHeaderBanner = Color.parseColor("#0F172A")

    fun formatShiftDuration(waktuBuka: Long, waktuTutup: Long): String {
        val durationMillis = (waktuTutup - waktuBuka).coerceAtLeast(0L)
        val totalMinutes = (durationMillis / 60_000L).toInt()
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 && minutes > 0 -> "$hours jam $minutes menit"
            hours > 0 -> "$hours jam"
            else -> "$minutes menit"
        }
    }

    fun buildFileName(
        pengaturan: PengaturanToko,
        report: ZReportData,
        generatedAtMillis: Long = report.waktuTutup
    ): String {
        val safeStore = pengaturan.namaToko
            .trim()
            .ifBlank { "Qilo" }
            .replace(Regex("[^A-Za-z0-9_-]+"), "_")
            .trim('_')
            .ifBlank { "Qilo" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
            .format(Date(generatedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()))
        return "ZReport_${safeStore}_$stamp.pdf"
    }

    fun exportAndShareZReportPdf(
        context: Context,
        shift: ShiftKasir,
        pengaturan: PengaturanToko,
        useModalAwal: Boolean = pengaturan.shiftUseModalAwal
    ): Result<File> = exportAndShareZReportPdf(
        context = context,
        report = BluetoothPrinterHelper.buildZReportData(shift, useModalAwal),
        pengaturan = pengaturan
    )

    fun exportAndShareZReportPdf(
        context: Context,
        report: ZReportData,
        pengaturan: PengaturanToko
    ): Result<File> {
        return try {
            val pdfFile = generateZReportPdfFile(context, report, pengaturan)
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
                    "Z-Report Tutup Shift - ${report.namaKasir} (${pengaturan.namaToko.ifBlank { "Qilo" }})"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Bagikan Laporan Z-Report PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(pdfFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun generateZReportPdfFile(
        context: Context,
        shift: ShiftKasir,
        pengaturan: PengaturanToko,
        useModalAwal: Boolean = pengaturan.shiftUseModalAwal,
        generatedAtMillis: Long = System.currentTimeMillis()
    ): File = generateZReportPdfFile(
        context = context,
        report = BluetoothPrinterHelper.buildZReportData(shift, useModalAwal),
        pengaturan = pengaturan,
        generatedAtMillis = generatedAtMillis
    )

    fun generateZReportPdfFile(
        context: Context,
        report: ZReportData,
        pengaturan: PengaturanToko,
        generatedAtMillis: Long = System.currentTimeMillis()
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply {
            if (!exists()) mkdirs()
        }
        val outputFile = File(exportDir, buildFileName(pengaturan, report, report.waktuTutup))
        val pageHeight = measureContentHeight(report, pengaturan).coerceAtLeast(MIN_PAGE_HEIGHT)
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, pageHeight, 1).create()
            val page = document.startPage(pageInfo)
            drawZReport(page.canvas, report, pengaturan, pageHeight, generatedAtMillis)
            document.finishPage(page)

            FileOutputStream(outputFile).use { fos ->
                document.writeTo(fos)
            }
        } finally {
            document.close()
        }
        return outputFile
    }

    internal fun measureContentHeight(
        report: ZReportData,
        pengaturan: PengaturanToko
    ): Int {
        var y = 40f + 92f // banner + padding
        if (pengaturan.alamatDanTelepon.isNotBlank() || pengaturan.nomorHp.isNotBlank()) {
            y += 22f
        }
        y += 120f // shift metadata card
        y += 120f // omzet section
        y += 180f // rekonsiliasi laci section + selisih card
        if (report.catatanBuka.isNotBlank()) {
            y += layoutHeight("Catatan Buka: ${report.catatanBuka}", bodyPaint(), CONTENT_WIDTH - 24f) + 12f
        }
        if (report.catatanTutup.isNotBlank()) {
            y += layoutHeight("Catatan Tutup: ${report.catatanTutup}", bodyPaint(), CONTENT_WIDTH - 24f) + 12f
        }
        y += 90f // bottom signature & footer margin
        return y.roundToInt()
    }

    private fun drawZReport(
        canvas: Canvas,
        report: ZReportData,
        pengaturan: PengaturanToko,
        pageHeight: Int,
        generatedAtMillis: Long
    ) {
        canvas.drawColor(Color.WHITE)
        var y = 36f

        // Header banner
        val storeName = pengaturan.namaToko.trim().ifBlank { "Qilo" }
        val bannerRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 84f)
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorHeaderBanner }
        canvas.drawRoundRect(bannerRect, 10f, 10f, bannerPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 10.5f
        }
        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5EEAD4")
            textSize = 10f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("Z-REPORT TUTUP SHIFT", MARGIN_X + 18f, y + 32f, titlePaint)
        canvas.drawText(storeName, MARGIN_X + 18f, y + 52f, subtitlePaint)
        val addressLine = listOf(pengaturan.alamatDanTelepon.trim(), pengaturan.nomorHp.trim())
            .filter { it.isNotBlank() }
            .joinToString(" • ")
        if (addressLine.isNotBlank()) {
            canvas.drawText(addressLine.take(64), MARGIN_X + 18f, y + 68f, subtitlePaint)
        }
        canvas.drawText("${report.jumlahTransaksi} TRANSAKSI", PAGE_WIDTH - MARGIN_X - 18f, y + 32f, badgePaint)
        y += 102f

        // Section 1: Informasi Shift
        y = drawSectionHeader(canvas, "1. Informasi Shift Kasir", y)
        val infoTop = y
        val infoRows = listOf(
            "Kasir Bertugas" to report.namaKasir.ifBlank { "Pemilik" },
            "Waktu Buka" to CurrencyFormatter.formatDateTime(report.waktuBuka),
            "Waktu Tutup" to CurrencyFormatter.formatDateTime(report.waktuTutup),
            "Durasi Shift" to formatShiftDuration(report.waktuBuka, report.waktuTutup),
            "Jumlah Transaksi" to "${report.jumlahTransaksi} transaksi"
        )
        val infoHeight = infoRows.size * 20f + 16f
        drawCardBox(canvas, MARGIN_X, infoTop, CONTENT_WIDTH, infoHeight)
        var rowY = infoTop + 20f
        infoRows.forEach { (label, value) ->
            drawKeyValue(canvas, label, value, MARGIN_X + 14f, PAGE_WIDTH - MARGIN_X - 14f, rowY, bold = false)
            rowY += 20f
        }
        y = infoTop + infoHeight + 18f

        // Section 2: Ringkasan Penjualan (Omzet Tunai vs QRIS)
        y = drawSectionHeader(canvas, "2. Ringkasan Penjualan (Omzet)", y)
        val salesTop = y
        val salesHeight = 3 * 22f + 22f
        drawCardBox(canvas, MARGIN_X, salesTop, CONTENT_WIDTH, salesHeight)
        var salesY = salesTop + 22f
        drawKeyValue(
            canvas = canvas,
            label = "Omzet Penjualan Tunai",
            value = CurrencyFormatter.formatRupiah(report.penjualanTunai),
            leftX = MARGIN_X + 14f,
            rightX = PAGE_WIDTH - MARGIN_X - 14f,
            y = salesY,
            valueColor = colorEmerald
        )
        salesY += 22f
        drawKeyValue(
            canvas = canvas,
            label = "Omzet Penjualan QRIS (Non-Tunai)",
            value = CurrencyFormatter.formatRupiah(report.penjualanQris),
            leftX = MARGIN_X + 14f,
            rightX = PAGE_WIDTH - MARGIN_X - 14f,
            y = salesY
        )
        salesY += 8f
        drawDivider(canvas, MARGIN_X + 14f, PAGE_WIDTH - MARGIN_X - 14f, salesY)
        salesY += 18f
        drawKeyValue(
            canvas = canvas,
            label = "Total Omzet Shift",
            value = CurrencyFormatter.formatRupiah(report.totalOmzet),
            leftX = MARGIN_X + 14f,
            rightX = PAGE_WIDTH - MARGIN_X - 14f,
            y = salesY,
            bold = true
        )
        y = salesTop + salesHeight + 18f

        // Section 3: Rekonsiliasi Kas & Laci
        y = drawSectionHeader(canvas, "3. Rekonsiliasi Kas Laci", y)
        val drawerTop = y
        val drawerHeight = 5 * 22f + 28f
        drawCardBox(canvas, MARGIN_X, drawerTop, CONTENT_WIDTH, drawerHeight)
        var drawerY = drawerTop + 22f
        drawKeyValue(
            canvas = canvas,
            label = "Kas Awal (Modal Laci)",
            value = CurrencyFormatter.formatRupiah(report.modalAwal),
            leftX = MARGIN_X + 14f,
            rightX = PAGE_WIDTH - MARGIN_X - 14f,
            y = drawerY
        )
        drawerY += 22f
        drawKeyValue(
            canvas = canvas,
            label = "(+) Penjualan Tunai",
            value = "+${CurrencyFormatter.formatRupiah(report.penjualanTunai)}",
            leftX = MARGIN_X + 14f,
            rightX = PAGE_WIDTH - MARGIN_X - 14f,
            y = drawerY,
            valueColor = colorEmerald
        )
        drawerY += 22f
        drawKeyValue(
            canvas = canvas,
            label = "(-) Pengeluaran Kas Kecil Tunai",
            value = "-${CurrencyFormatter.formatRupiah(report.kasKecilCash)}",
            leftX = MARGIN_X + 14f,
            rightX = PAGE_WIDTH - MARGIN_X - 14f,
            y = drawerY,
            valueColor = colorRed
        )
        drawerY += 8f
        drawDivider(canvas, MARGIN_X + 14f, PAGE_WIDTH - MARGIN_X - 14f, drawerY)
        drawerY += 18f
        drawKeyValue(
            canvas = canvas,
            label = "Uang Tunai Diharapkan di Laci",
            value = CurrencyFormatter.formatRupiah(report.uangDiharapkan),
            leftX = MARGIN_X + 14f,
            rightX = PAGE_WIDTH - MARGIN_X - 14f,
            y = drawerY,
            bold = true,
            valueColor = colorEmerald
        )
        drawerY += 22f
        drawKeyValue(
            canvas = canvas,
            label = "Uang Fisik Aktual (Hitung Laci)",
            value = CurrencyFormatter.formatRupiah(report.uangFisikAktual),
            leftX = MARGIN_X + 14f,
            rightX = PAGE_WIDTH - MARGIN_X - 14f,
            y = drawerY,
            bold = true
        )
        y = drawerTop + drawerHeight + 14f

        // Selisih highlight banner
        val isPositiveOrZero = report.selisih >= 0L
        val selisihBg = if (isPositiveOrZero) colorEmeraldSoft else colorRedSoft
        val selisihFg = if (isPositiveOrZero) colorEmerald else colorRed
        val selisihStatus = when {
            report.selisih == 0L -> "Selisih Kas Laci (Klop)"
            report.selisih > 0L -> "Selisih Kas Laci (Lebih)"
            else -> "Selisih Kas Laci (Kurang)"
        }
        val selisihAmount = when {
            report.selisih == 0L -> "Rp 0"
            report.selisih > 0L -> "+${CurrencyFormatter.formatRupiah(report.selisih)}"
            else -> "-${CurrencyFormatter.formatRupiah(-report.selisih)}"
        }
        val selisihRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 44f)
        canvas.drawRoundRect(selisihRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = selisihBg })
        drawKeyValue(
            canvas = canvas,
            label = selisihStatus,
            value = selisihAmount,
            leftX = MARGIN_X + 14f,
            rightX = PAGE_WIDTH - MARGIN_X - 14f,
            y = y + 27f,
            bold = true,
            labelColor = selisihFg,
            valueColor = selisihFg,
            fontSize = 12f
        )
        y += 62f

        // Catatan Shift (if any)
        if (report.catatanBuka.isNotBlank() || report.catatanTutup.isNotBlank()) {
            y = drawSectionHeader(canvas, "4. Catatan Shift", y)
            val noteLines = buildList {
                if (report.catatanBuka.isNotBlank()) add("Catatan Buka : ${report.catatanBuka}")
                if (report.catatanTutup.isNotBlank()) add("Catatan Tutup: ${report.catatanTutup}")
            }.joinToString("\n")
            val textH = layoutHeight(noteLines, bodyPaint(), CONTENT_WIDTH - 28f)
            drawCardBox(canvas, MARGIN_X, y, CONTENT_WIDTH, textH + 20f)
            drawWrappedText(
                canvas = canvas,
                text = noteLines,
                paint = bodyPaint(),
                x = MARGIN_X + 14f,
                y = y + 10f,
                width = CONTENT_WIDTH - 28f
            )
            y += textH + 34f
        }

        // Footer
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorMuted
            textSize = 9f
        }
        val footerRightPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorMuted
            textSize = 9f
            textAlign = Paint.Align.RIGHT
        }
        val footerY = (pageHeight - 30f).coerceAtLeast(y + 18f)
        drawDivider(canvas, MARGIN_X, PAGE_WIDTH - MARGIN_X, footerY - 14f)
        canvas.drawText(
            "Qilo POS • Z-Report Shift",
            MARGIN_X,
            footerY,
            footerPaint
        )
        canvas.drawText(
            "Diekspor: ${CurrencyFormatter.formatDateTime(generatedAtMillis)}",
            PAGE_WIDTH - MARGIN_X,
            footerY,
            footerRightPaint
        )
    }

    private fun drawSectionHeader(canvas: Canvas, title: String, y: Float): Float {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInk
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(title, MARGIN_X, y + 12f, paint)
        return y + 20f
    }

    private fun drawCardBox(canvas: Canvas, x: Float, y: Float, w: Float, h: Float) {
        val rect = RectF(x, y, x + w, y + h)
        canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorCardBg })
        canvas.drawRoundRect(
            rect,
            8f,
            8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorBorder
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
        )
    }

    private fun drawDivider(canvas: Canvas, startX: Float, endX: Float, y: Float) {
        canvas.drawLine(
            startX,
            y,
            endX,
            y,
            Paint().apply {
                color = colorBorder
                strokeWidth = 1f
            }
        )
    }

    private fun drawKeyValue(
        canvas: Canvas,
        label: String,
        value: String,
        leftX: Float,
        rightX: Float,
        y: Float,
        bold: Boolean = false,
        labelColor: Int = if (bold) colorInk else colorMuted,
        valueColor: Int = colorInk,
        fontSize: Float = if (bold) 11f else 10f
    ) {
        val leftPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor
            textSize = fontSize
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
        val rightPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = valueColor
            textSize = fontSize
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        canvas.drawText(label, leftX, y, leftPaint)
        canvas.drawText(value, rightX, y, rightPaint)
    }

    private fun bodyPaint() = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorInk
        textSize = 10f
    }

    private fun layoutHeight(text: String, paint: TextPaint, width: Float): Float {
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.roundToInt().coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1f)
            .build()
        return layout.height.toFloat()
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Float
    ): Float {
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.roundToInt().coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }
}
