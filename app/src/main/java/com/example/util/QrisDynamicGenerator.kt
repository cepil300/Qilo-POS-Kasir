package com.example.util

import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.util.Locale

data class QrisTlvTag(
    val tag: String,
    val value: String
)

data class QrisValidationResult(
    val isValid: Boolean,
    val normalizedPayload: String = "",
    val pointOfInitiationMethod: String? = null,
    val merchantName: String? = null,
    val merchantCity: String? = null,
    val currencyCode: String? = null,
    val countryCode: String? = null,
    val existingAmountRupiah: Long? = null,
    val errorMessage: String? = null
)

object QrisDynamicGenerator {

    private const val TAG_PAYLOAD_FORMAT = "00"
    private const val TAG_POINT_OF_INITIATION = "01"
    private const val TAG_TRANSACTION_CURRENCY = "53"
    private const val TAG_TRANSACTION_AMOUNT = "54"
    private const val TAG_COUNTRY_CODE = "58"
    private const val TAG_MERCHANT_NAME = "59"
    private const val TAG_MERCHANT_CITY = "60"
    private const val TAG_CRC = "63"

    private const val POI_STATIC = "11"
    private const val POI_DYNAMIC = "12"
    private const val CRC_LENGTH_PREFIX = "6304"

    fun normalizeRawPayload(raw: String): String {
        return raw.replace("\r", "").replace("\n", "").trim()
    }

    /**
     * Mem-parsing string EMVCo TLV (Tag 2 digit + Length 2 digit + Value).
     * Mengembalikan Result.failure jika format TLV rusak/terpotong.
     */
    fun parseTlv(payload: String): Result<List<QrisTlvTag>> {
        val clean = normalizeRawPayload(payload)
        if (clean.isEmpty()) {
            return Result.failure(IllegalArgumentException("Payload QRIS kosong."))
        }
        val tags = mutableListOf<QrisTlvTag>()
        var index = 0
        while (index < clean.length) {
            if (index + 4 > clean.length) {
                return Result.failure(
                    IllegalArgumentException("Format TLV tidak lengkap pada posisi $index.")
                )
            }
            val tag = clean.substring(index, index + 2)
            if (!tag.all { it.isLetterOrDigit() }) {
                return Result.failure(
                    IllegalArgumentException("Tag TLV tidak valid: '$tag'.")
                )
            }
            val lengthStr = clean.substring(index + 2, index + 4)
            val valueLength = lengthStr.toIntOrNull()
                ?: return Result.failure(
                    IllegalArgumentException("Panjang tag '$tag' tidak valid: '$lengthStr'.")
                )
            if (valueLength < 0) {
                return Result.failure(
                    IllegalArgumentException("Panjang tag '$tag' negatif.")
                )
            }
            val valueStart = index + 4
            val valueEnd = valueStart + valueLength
            if (valueEnd > clean.length) {
                return Result.failure(
                    IllegalArgumentException("Panjang nilai tag '$tag' ($valueLength) melebihi sisa payload.")
                )
            }
            val value = clean.substring(valueStart, valueEnd)
            tags.add(QrisTlvTag(tag = tag, value = value))
            index = valueEnd
        }
        if (tags.isEmpty()) {
            return Result.failure(IllegalArgumentException("Tidak ada tag TLV QRIS ditemukan."))
        }
        return Result.success(tags)
    }

    fun formatTlvTag(tag: String, value: String): String {
        require(tag.length == 2) { "Tag TLV harus 2 karakter." }
        require(value.length <= 99) { "Nilai tag '$tag' melebihi batas maksimal 99 karakter." }
        val len = value.length.toString().padStart(2, '0')
        return "$tag$len$value"
    }

    /**
     * Menghitung checksum CRC-16/CCITT-FALSE:
     * Polynomial = 0x1021, Initial Value = 0xFFFF, tanpa final XOR.
     */
    fun computeCrc16CcittFalse(data: String): String {
        var crc = 0xFFFF
        val bytes = data.toByteArray(Charsets.UTF_8)
        for (b in bytes) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            for (bit in 0 until 8) {
                crc = if ((crc and 0x8000) != 0) {
                    (crc shl 1) xor 0x1021
                } else {
                    crc shl 1
                }
                crc = crc and 0xFFFF
            }
        }
        return crc.toString(16).uppercase(Locale.US).padStart(4, '0')
    }

    /**
     * Memvalidasi payload QRIS EMVCo (struktur TLV, tag wajib, posisi tag 63, dan kecocokan CRC-16).
     */
    fun validatePayload(rawPayload: String): QrisValidationResult {
        val clean = normalizeRawPayload(rawPayload)
        if (clean.isBlank()) {
            return QrisValidationResult(
                isValid = false,
                errorMessage = "String payload QRIS masih kosong."
            )
        }
        val parsed = parseTlv(clean).getOrElse { err ->
            return QrisValidationResult(
                isValid = false,
                errorMessage = err.message ?: "Format TLV QRIS tidak valid."
            )
        }
        val tagMap = parsed.associate { it.tag to it.value }
        val formatIndicator = tagMap[TAG_PAYLOAD_FORMAT]
        if (formatIndicator.isNullOrBlank()) {
            return QrisValidationResult(
                isValid = false,
                errorMessage = "Tag 00 (Payload Format Indicator) tidak ditemukan."
            )
        }
        val hasQrisCoreTags = tagMap.containsKey(TAG_MERCHANT_NAME) ||
            tagMap.containsKey(TAG_COUNTRY_CODE) ||
            tagMap.containsKey(TAG_TRANSACTION_CURRENCY)
        if (!hasQrisCoreTags) {
            return QrisValidationResult(
                isValid = false,
                errorMessage = "QR bukan payload QRIS merchant yang valid."
            )
        }

        val lastTag = parsed.last()
        if (lastTag.tag != TAG_CRC || lastTag.value.length != 4) {
            return QrisValidationResult(
                isValid = false,
                errorMessage = "Tag checksum CRC (6304) tidak ditemukan di akhir payload."
            )
        }

        val payloadBeforeCrcValue = clean.dropLast(4)
        val expectedCrc = computeCrc16CcittFalse(payloadBeforeCrcValue)
        if (!lastTag.value.equals(expectedCrc, ignoreCase = true)) {
            return QrisValidationResult(
                isValid = false,
                errorMessage = "Checksum CRC-16 QRIS tidak cocok (seharusnya $expectedCrc, terbaca ${lastTag.value})."
            )
        }

        val existingAmount = tagMap[TAG_TRANSACTION_AMOUNT]
            ?.substringBefore('.')
            ?.toLongOrNull()

        return QrisValidationResult(
            isValid = true,
            normalizedPayload = clean,
            pointOfInitiationMethod = tagMap[TAG_POINT_OF_INITIATION],
            merchantName = tagMap[TAG_MERCHANT_NAME]?.trim()?.takeIf { it.isNotBlank() },
            merchantCity = tagMap[TAG_MERCHANT_CITY]?.trim()?.takeIf { it.isNotBlank() },
            currencyCode = tagMap[TAG_TRANSACTION_CURRENCY],
            countryCode = tagMap[TAG_COUNTRY_CODE],
            existingAmountRupiah = existingAmount
        )
    }

    /**
     * Mengonversi payload QRIS Statis menjadi QRIS Dinamis sesuai nominal Rupiah (bilangan bulat):
     * - Mengubah Tag 01 dari "11" menjadi "12" (atau menyisipkan 010212 setelah Tag 00)
     * - Menyisipkan/memperbarui Tag 54 dengan nominal bulat Rupiah tanpa desimal
     * - Menghitung ulang CRC-16/CCITT-FALSE pada Tag 6304
     */
    fun toDynamicQris(staticPayload: String, amountRupiah: Long): Result<String> {
        if (amountRupiah <= 0L) {
            return Result.failure(IllegalArgumentException("Nominal QRIS dinamis harus lebih dari Rp 0."))
        }
        val validation = validatePayload(staticPayload)
        if (!validation.isValid) {
            return Result.failure(
                IllegalArgumentException(validation.errorMessage ?: "Payload QRIS statis tidak valid.")
            )
        }

        val parsed = parseTlv(validation.normalizedPayload).getOrElse {
            return Result.failure(it)
        }

        val amountString = amountRupiah.toString()
        val bodyTagsWithoutCrc = parsed.filterNot { it.tag == TAG_CRC }
        val updatedTags = mutableListOf<QrisTlvTag>()

        var hasPoiTag = false
        var hasAmountTag = false

        for (item in bodyTagsWithoutCrc) {
            when (item.tag) {
                TAG_POINT_OF_INITIATION -> {
                    val nextValue = if (item.value == POI_STATIC) POI_DYNAMIC else POI_DYNAMIC
                    updatedTags.add(QrisTlvTag(TAG_POINT_OF_INITIATION, nextValue))
                    hasPoiTag = true
                }
                TAG_TRANSACTION_AMOUNT -> {
                    updatedTags.add(QrisTlvTag(TAG_TRANSACTION_AMOUNT, amountString))
                    hasAmountTag = true
                }
                else -> updatedTags.add(item)
            }
        }

        if (!hasPoiTag) {
            val insertPoiIdx = updatedTags.indexOfFirst { it.tag == TAG_PAYLOAD_FORMAT }
                .let { if (it >= 0) it + 1 else 0 }
            updatedTags.add(insertPoiIdx, QrisTlvTag(TAG_POINT_OF_INITIATION, POI_DYNAMIC))
        }

        if (!hasAmountTag) {
            val afterCurrencyIdx = updatedTags.indexOfFirst { it.tag == TAG_TRANSACTION_CURRENCY }
            val beforeLaterTagIdx = updatedTags.indexOfFirst {
                val numeric = it.tag.toIntOrNull()
                numeric != null && numeric > 54
            }
            val insertAmountIdx = when {
                afterCurrencyIdx >= 0 -> afterCurrencyIdx + 1
                beforeLaterTagIdx >= 0 -> beforeLaterTagIdx
                else -> updatedTags.size
            }
            updatedTags.add(insertAmountIdx, QrisTlvTag(TAG_TRANSACTION_AMOUNT, amountString))
        }

        val bodyBuilder = StringBuilder()
        for (entry in updatedTags) {
            bodyBuilder.append(formatTlvTag(entry.tag, entry.value))
        }
        bodyBuilder.append(CRC_LENGTH_PREFIX)

        val crc = computeCrc16CcittFalse(bodyBuilder.toString())
        bodyBuilder.append(crc)

        return Result.success(bodyBuilder.toString())
    }

    fun generateQrBitMatrix(payload: String, sizePx: Int = 720): BitMatrix {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        return QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    }

    fun generateQrBitmap(payload: String, sizePx: Int = 720): Bitmap? {
        if (payload.isBlank() || sizePx <= 0) return null
        return runCatching {
            val matrix = generateQrBitMatrix(payload, sizePx)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        }.getOrNull()
    }

    fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        if (bitmap.width <= 0 || bitmap.height <= 0) return null
        val candidates = buildBitmapDecodeCandidates(bitmap)
        try {
            for (candidate in candidates) {
                val decoded = decodeSingleBitmap(candidate)
                if (!decoded.isNullOrBlank()) {
                    return normalizeRawPayload(decoded)
                }
            }
        } finally {
            for (candidate in candidates) {
                if (candidate !== bitmap && !candidate.isRecycled) {
                    runCatching { candidate.recycle() }
                }
            }
        }
        return null
    }

    private fun buildBitmapDecodeCandidates(source: Bitmap): List<Bitmap> {
        val list = mutableListOf<Bitmap>()
        val safeSource = if (source.config == Bitmap.Config.ARGB_8888) {
            source
        } else {
            source.copy(Bitmap.Config.ARGB_8888, false) ?: source
        }
        list.add(safeSource)

        val maxSide = maxOf(safeSource.width, safeSource.height)
        if (maxSide > 900) {
            val scale = 900f / maxSide.toFloat()
            val w = (safeSource.width * scale).toInt().coerceAtLeast(1)
            val h = (safeSource.height * scale).toInt().coerceAtLeast(1)
            runCatching { Bitmap.createScaledBitmap(safeSource, w, h, true) }.getOrNull()?.let {
                list.add(it)
            }
        }

        // Poster QRIS sering memanjang vertikal dengan kode QR di bagian tengah
        if (safeSource.height > (safeSource.width * 1.15f) && safeSource.width >= 100) {
            val cropSide = (safeSource.width * 0.92f).toInt().coerceAtMost(safeSource.height)
            val cropLeft = ((safeSource.width - cropSide) / 2).coerceAtLeast(0)
            val cropTop = ((safeSource.height - cropSide) / 2).coerceAtLeast(0)
            if (cropSide >= 64) {
                runCatching {
                    Bitmap.createBitmap(safeSource, cropLeft, cropTop, cropSide, cropSide)
                }.getOrNull()?.let { list.add(it) }
            }
        }
        return list
    }

    private fun decodeSingleBitmap(bitmap: Bitmap): String? {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return null
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val source = RGBLuminanceSource(width, height, pixels)
        val invertedSource = source.invert()
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            DecodeHintType.CHARACTER_SET to "UTF-8"
        )
        val reader = MultiFormatReader()

        val attempts = listOf(
            BinaryBitmap(HybridBinarizer(source)),
            BinaryBitmap(GlobalHistogramBinarizer(source)),
            BinaryBitmap(HybridBinarizer(invertedSource))
        )
        for (binaryBitmap in attempts) {
            val result = runCatching { reader.decode(binaryBitmap, hints) }.getOrNull()
            if (result != null && !result.text.isNullOrBlank()) {
                return result.text
            }
            reader.reset()
        }
        return null
    }
}
