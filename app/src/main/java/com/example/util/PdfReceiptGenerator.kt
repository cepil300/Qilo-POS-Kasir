package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.TransaksiWithDetails
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/**
 * Menghasilkan file PDF struk transaksi bergaya kertas thermal 58mm/80mm
 * dan membagikannya melalui Android ShareSheet (application/pdf).
 */
object PdfReceiptGenerator {

    private const val PAGE_WIDTH = 300
    private const val MARGIN_X = 18f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)

    fun generateAndShareReceiptPdf(
        context: Context,
        transaksiWithDetails: TransaksiWithDetails,
        pengaturan: PengaturanToko
    ): Result<File> {
        return try {
            val pdfFile = generateReceiptPdfFile(context, transaksiWithDetails, pengaturan)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Struk ${transaksiWithDetails.transaksi.nomorStruk}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Bagikan Struk PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(pdfFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun generateReceiptPdfFile(
        context: Context,
        twd: TransaksiWithDetails,
        pengaturan: PengaturanToko
    ): File {
        val receiptsDir = File(context.cacheDir, "receipts").apply {
            if (!exists()) mkdirs()
        }
        val safeNomor = twd.transaksi.nomorStruk.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outputFile = File(receiptsDir, "Struk_$safeNomor.pdf")

        val logoBitmap = if (pengaturan.tampilkanLogo && pengaturan.logoPath.isNotBlank()) {
            decodeScaledLogo(pengaturan.logoPath, maxWidthPx = 220, maxHeightPx = 140)
        } else {
            null
        }

        val pageHeight = measureReceiptHeight(twd, pengaturan, logoBitmap)
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, pageHeight, 1).create()
            val page = document.startPage(pageInfo)
            drawReceipt(page.canvas, twd, pengaturan, logoBitmap)
            document.finishPage(page)

            FileOutputStream(outputFile).use { fos ->
                document.writeTo(fos)
            }
        } finally {
            document.close()
            logoBitmap?.recycle()
        }
        return outputFile
    }

    private fun measureReceiptHeight(
        twd: TransaksiWithDetails,
        pengaturan: PengaturanToko,
        logoBitmap: Bitmap?
    ): Int {
        var y = 20f
        if (logoBitmap != null) {
            val (_, scaledH) = scaledLogoSize(logoBitmap)
            y += scaledH + 8f
        }
        y += layoutHeight(pengaturan.namaToko.ifBlank { "Qilo" }, titlePaint(), CONTENT_WIDTH) + 3f
        if (pengaturan.headerTambahan.isNotBlank()) {
            y += layoutHeight(pengaturan.headerTambahan, subCenterPaint(), CONTENT_WIDTH) + 2f
        }
        if (pengaturan.alamatDanTelepon.isNotBlank()) {
            y += layoutHeight(pengaturan.alamatDanTelepon, subCenterPaint(), CONTENT_WIDTH) + 2f
        }
        if (pengaturan.nomorHp.isNotBlank()) {
            y += layoutHeight(pengaturan.nomorHp, subCenterPaint(), CONTENT_WIDTH) + 2f
        }
        y += 22f // nomorStruk pill badge below header
        y += 14f // divider

        val t = twd.transaksi
        if (t.isVoid) {
            y += 18f
            if (t.alasanVoid.isNotBlank()) {
                y += layoutHeight("Alasan Void: ${t.alasanVoid}", smallGrayPaint(), CONTENT_WIDTH) + 4f
            }
        }
        y += 15f // kasir & waktu
        y += 15f // tipe pesanan & metode bayar
        if (t.namaPelanggan.isNotBlank()) y += 15f // pelanggan
        y += 14f // divider

        val itemLeftWidth = CONTENT_WIDTH - 76f
        twd.details.forEach { d ->
            y += layoutHeight("${d.qty}x ${d.namaMenu}", itemTitlePaint(), itemLeftWidth) + 2f
            if (d.addOnsSummary.isNotBlank()) {
                y += layoutHeight("+ ${d.addOnsSummary}", smallGrayPaint(), CONTENT_WIDTH - 10f) + 2f
            }
            if (d.catatan.isNotBlank()) {
                y += layoutHeight("Catatan: ${d.catatan}", smallGrayPaint(), CONTENT_WIDTH - 10f) + 2f
            }
            y += 12f // @ unitPrice
            y += 6f
        }

        y += 14f // divider
        y += 15f // subtotal
        if (t.diskonRupiah > 0L) {
            y += 15f
            if (t.keteranganDiskon.isNotBlank()) {
                y += layoutHeight("Ket: ${t.keteranganDiskon}", smallGrayPaint(), CONTENT_WIDTH - 10f) + 2f
            }
        }
        if (t.serviceChargeRupiah > 0L) y += 15f
        if (t.pajakRupiah > 0L) y += 15f
        if (t.pembulatanRupiah != 0L) y += 15f
        y += 20f // TOTAL
        if (t.nominalTunai > 0L && t.nominalQris > 0L) {
            y += 30f // Tunai + QRIS split
        } else {
            y += 15f // bayar
            if (t.metodePembayaran == "Tunai") y += 15f
        }
        y += 16f // divider

        if (pengaturan.footerStruk.isNotBlank()) {
            y += layoutHeight(pengaturan.footerStruk, subCenterPaint(), CONTENT_WIDTH) + 6f
        }
        y += 22f
        return y.roundToInt().coerceAtLeast(320)
    }

    private fun drawReceipt(
        canvas: Canvas,
        twd: TransaksiWithDetails,
        pengaturan: PengaturanToko,
        logoBitmap: Bitmap?
    ) {
        canvas.drawColor(Color.WHITE)
        var y = 20f

        if (logoBitmap != null) {
            val (w, h) = scaledLogoSize(logoBitmap)
            val left = (PAGE_WIDTH - w) / 2f
            canvas.drawBitmap(logoBitmap, null, RectF(left, y, left + w, y + h), Paint(Paint.FILTER_BITMAP_FLAG))
            y += h + 8f
        }

        y += drawWrappedText(
            canvas,
            pengaturan.namaToko.ifBlank { "Qilo" },
            titlePaint(),
            MARGIN_X,
            y,
            CONTENT_WIDTH,
            Layout.Alignment.ALIGN_CENTER
        ) + 3f

        if (pengaturan.headerTambahan.isNotBlank()) {
            y += drawWrappedText(
                canvas,
                pengaturan.headerTambahan,
                subCenterPaint(),
                MARGIN_X,
                y,
                CONTENT_WIDTH,
                Layout.Alignment.ALIGN_CENTER
            ) + 2f
        }

        if (pengaturan.alamatDanTelepon.isNotBlank()) {
            y += drawWrappedText(
                canvas,
                pengaturan.alamatDanTelepon,
                subCenterPaint(),
                MARGIN_X,
                y,
                CONTENT_WIDTH,
                Layout.Alignment.ALIGN_CENTER
            ) + 2f
        }

        if (pengaturan.nomorHp.isNotBlank()) {
            y += drawWrappedText(
                canvas,
                pengaturan.nomorHp,
                subCenterPaint(),
                MARGIN_X,
                y,
                CONTENT_WIDTH,
                Layout.Alignment.ALIGN_CENTER
            ) + 2f
        }

        val t = twd.transaksi
        y += 4f
        val badgeText = t.nomorStruk
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val badgeW = (badgeTextPaint.measureText(badgeText) + 18f).coerceAtMost(CONTENT_WIDTH)
        val badgeLeft = (PAGE_WIDTH - badgeW) / 2f
        val badgeRect = RectF(badgeLeft, y, badgeLeft + badgeW, y + 18f)
        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EFECE6")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(badgeRect, 5f, 5f, badgeBgPaint)
        canvas.drawText(badgeText, PAGE_WIDTH / 2f, y + 12.5f, badgeTextPaint)
        y += 24f

        drawDashedDivider(canvas, y)
        y += 12f

        if (t.isVoid) {
            val voidPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 10.5f
                typeface = Typeface.DEFAULT_BOLD
            }
            y += drawWrappedText(
                canvas,
                "*** TRANSAKSI VOID (DIBATALKAN) ***",
                voidPaint,
                MARGIN_X,
                y,
                CONTENT_WIDTH,
                Layout.Alignment.ALIGN_CENTER
            ) + 2f
            if (t.alasanVoid.isNotBlank()) {
                y += drawWrappedText(
                    canvas,
                    "Alasan: ${t.alasanVoid} (${t.voidOleh.ifBlank { "Pemilik" }})",
                    smallGrayPaint(),
                    MARGIN_X,
                    y,
                    CONTENT_WIDTH,
                    Layout.Alignment.ALIGN_CENTER
                ) + 4f
            }
        }
        val kasir = t.namaKasir.ifBlank { "Pemilik" }
        y += drawLeftMetaRow(canvas, "Kasir", "$kasir • ${CurrencyFormatter.formatDateTime(t.waktuTransaksi)}", y)
        val tipeDisplay = if (t.tipePesanan == "Dine-In" && t.nomorMeja.isNotBlank()) {
            "${t.tipePesanan} (Meja ${t.nomorMeja})"
        } else {
            t.tipePesanan.ifBlank { "Dine-In" }
        }
        val pesananSummary = listOfNotNull(
            tipeDisplay.takeIf { it.isNotBlank() },
            t.metodePembayaran.takeIf { it.isNotBlank() }
        ).joinToString(" • ")
        y += drawLeftMetaRow(canvas, "Pesanan", pesananSummary, y)
        if (t.namaPelanggan.isNotBlank()) {
            y += drawLeftMetaRow(canvas, "Pelanggan", t.namaPelanggan, y)
        }

        y += 4f
        drawDashedDivider(canvas, y)
        y += 10f

        val itemLeftWidth = CONTENT_WIDTH - 76f
        val rightPaint = monoRightPaint(bold = true)
        twd.details.forEach { d ->
            val unitPrice = d.hargaSatuanMenu + d.hargaTambahanAddOn
            val titleHeight = drawWrappedText(
                canvas,
                "${d.qty}x ${d.namaMenu}",
                itemTitlePaint(),
                MARGIN_X,
                y,
                itemLeftWidth,
                Layout.Alignment.ALIGN_NORMAL
            )
            canvas.drawText(
                CurrencyFormatter.formatRupiah(d.subtotalItem),
                PAGE_WIDTH - MARGIN_X,
                y + 10f,
                rightPaint
            )
            y += titleHeight + 2f

            if (d.addOnsSummary.isNotBlank()) {
                y += drawWrappedText(
                    canvas,
                    "+ ${d.addOnsSummary}",
                    smallGrayPaint(),
                    MARGIN_X + 8f,
                    y,
                    CONTENT_WIDTH - 10f,
                    Layout.Alignment.ALIGN_NORMAL
                ) + 2f
            }
            if (d.catatan.isNotBlank()) {
                y += drawWrappedText(
                    canvas,
                    "Catatan: ${d.catatan}",
                    smallGrayPaint(),
                    MARGIN_X + 8f,
                    y,
                    CONTENT_WIDTH - 10f,
                    Layout.Alignment.ALIGN_NORMAL
                ) + 2f
            }
            canvas.drawText(
                "@ ${CurrencyFormatter.formatRupiah(unitPrice)}",
                MARGIN_X + 8f,
                y + 8f,
                smallGrayPaint()
            )
            y += 16f
        }

        drawDashedDivider(canvas, y)
        y += 12f

        y += drawKeyValueRow(canvas, "Subtotal", CurrencyFormatter.formatRupiah(t.subtotal), y)
        if (t.diskonRupiah > 0L) {
            val diskonLabel = if (t.tipeDiskon.equals("PERSEN", ignoreCase = true) && t.nilaiDiskon > 0L) {
                "Diskon (${t.nilaiDiskon}%)"
            } else {
                "Diskon"
            }
            y += drawKeyValueRow(canvas, diskonLabel, "-${CurrencyFormatter.formatRupiah(t.diskonRupiah)}", y)
            if (t.keteranganDiskon.isNotBlank()) {
                y += drawWrappedText(
                    canvas,
                    "Ket: ${t.keteranganDiskon}",
                    smallGrayPaint(),
                    MARGIN_X + 8f,
                    y,
                    CONTENT_WIDTH - 10f,
                    Layout.Alignment.ALIGN_NORMAL
                ) + 2f
            }
        }
        if (t.serviceChargeRupiah > 0L) {
            y += drawKeyValueRow(
                canvas,
                "Service (${formatPct(t.serviceChargePersen)}%)",
                CurrencyFormatter.formatRupiah(t.serviceChargeRupiah),
                y
            )
        }
        if (t.pajakRupiah > 0L) {
            y += drawKeyValueRow(
                canvas,
                "Pajak (${formatPct(t.pajakPersen)}%)",
                CurrencyFormatter.formatRupiah(t.pajakRupiah),
                y
            )
        }
        if (t.pembulatanRupiah != 0L) {
            y += drawKeyValueRow(
                canvas,
                "Pembulatan Tunai",
                CashRoundingHelper.formatSignedRupiah(t.pembulatanRupiah),
                y
            )
        }
        y += 3f
        val totalLabel = if (t.isVoid) "TOTAL (VOID)" else "TOTAL BAYAR"
        y += drawTotalRow(canvas, totalLabel, CurrencyFormatter.formatRupiah(t.totalBayar), y)
        y += 2f
        if (t.nominalTunai > 0L && t.nominalQris > 0L) {
            y += drawKeyValueRow(canvas, "Bayar Tunai", CurrencyFormatter.formatRupiah(t.nominalTunai), y)
            y += drawKeyValueRow(canvas, "Bayar QRIS", CurrencyFormatter.formatRupiah(t.nominalQris), y)
        } else {
            y += drawKeyValueRow(canvas, "Diterima (${t.metodePembayaran})", CurrencyFormatter.formatRupiah(t.uangDiterima), y)
            if (t.metodePembayaran == "Tunai") {
                y += drawKeyValueRow(canvas, "Kembalian", CurrencyFormatter.formatRupiah(t.kembalian), y, bold = true)
            }
        }

        y += 6f
        drawDashedDivider(canvas, y)
        y += 12f

        if (pengaturan.footerStruk.isNotBlank()) {
            drawWrappedText(
                canvas,
                pengaturan.footerStruk,
                subCenterPaint(),
                MARGIN_X,
                y,
                CONTENT_WIDTH,
                Layout.Alignment.ALIGN_CENTER
            )
        }
    }

    private fun drawDashedDivider(canvas: Canvas, y: Float) {
        val paint = Paint().apply {
            color = Color.parseColor("#8C7B70")
            strokeWidth = 1f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
        }
        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, paint)
    }

    private fun drawLeftMetaRow(
        canvas: Canvas,
        label: String,
        value: String,
        y: Float
    ): Float {
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9f
            typeface = Typeface.DEFAULT
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9f
            typeface = Typeface.DEFAULT
        }
        canvas.drawText(label, MARGIN_X, y + 9f, labelPaint)
        canvas.drawText(": $value", MARGIN_X + 52f, y + 9f, valuePaint)
        return 15f
    }

    private fun drawKeyValueRow(
        canvas: Canvas,
        label: String,
        value: String,
        y: Float,
        bold: Boolean = false
    ): Float {
        val leftPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9f
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
        val rightPaint = monoRightPaint(bold = bold, size = 9f)
        canvas.drawText(label, MARGIN_X, y + 9f, leftPaint)
        canvas.drawText(value, PAGE_WIDTH - MARGIN_X, y + 9f, rightPaint)
        return 15f
    }

    private fun drawTotalRow(canvas: Canvas, label: String, value: String, y: Float): Float {
        val leftPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9f
            typeface = Typeface.DEFAULT_BOLD
        }
        val rightPaint = monoRightPaint(bold = true, size = 9f)
        canvas.drawText(label, MARGIN_X, y + 9f, leftPaint)
        canvas.drawText(value, PAGE_WIDTH - MARGIN_X, y + 9f, rightPaint)
        return 15f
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
        width: Float,
        alignment: Layout.Alignment
    ): Float {
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.roundToInt().coerceAtLeast(1))
            .setAlignment(alignment)
            .setLineSpacing(2f, 1f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun titlePaint() = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
    }

    private fun subCenterPaint() = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 8.5f
        typeface = Typeface.DEFAULT
    }

    private fun itemTitlePaint() = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 9.5f
        typeface = Typeface.DEFAULT_BOLD
    }

    private fun smallGrayPaint() = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 8f
        typeface = Typeface.DEFAULT
    }

    private fun monoRightPaint(bold: Boolean, size: Float = 9.5f) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = size
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create(Typeface.MONOSPACE, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun decodeScaledLogo(path: String, maxWidthPx: Int, maxHeightPx: Int): Bitmap? {
        return try {
            val file = File(path)
            if (!file.exists() || file.length() <= 0L) return null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, opts)
            if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
            var sampleSize = 1
            while (opts.outWidth / sampleSize > maxWidthPx * 2 || opts.outHeight / sampleSize > maxHeightPx * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(path, decodeOpts)
        } catch (_: Throwable) {
            null
        }
    }

    private fun scaledLogoSize(bitmap: Bitmap): Pair<Float, Float> {
        val maxW = 86f
        val maxH = 54f
        val ratio = minOf(maxW / bitmap.width.toFloat(), maxH / bitmap.height.toFloat(), 1f)
        return (bitmap.width * ratio) to (bitmap.height * ratio)
    }

    private fun formatPct(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString() else String.format(java.util.Locale.US, "%.1f", value)
    }
}
