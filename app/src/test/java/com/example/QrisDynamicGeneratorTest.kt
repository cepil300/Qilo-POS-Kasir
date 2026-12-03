package com.example

import com.example.util.QrisDynamicGenerator
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.HybridBinarizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrisDynamicGeneratorTest {

    private fun buildValidSampleQris(
        poi: String = "11",
        amount: String? = null,
        merchantName: String = "Kopi Qilo",
        merchantCity: String = "Jakarta"
    ): String {
        val body = buildString {
            append(QrisDynamicGenerator.formatTlvTag("00", "01"))
            append(QrisDynamicGenerator.formatTlvTag("01", poi))
            append(QrisDynamicGenerator.formatTlvTag("26", "0011ID.CO.QILO011893600914000000000102150000000000000010303UMI"))
            append(QrisDynamicGenerator.formatTlvTag("52", "5814"))
            append(QrisDynamicGenerator.formatTlvTag("53", "360"))
            if (amount != null) {
                append(QrisDynamicGenerator.formatTlvTag("54", amount))
            }
            append(QrisDynamicGenerator.formatTlvTag("58", "ID"))
            append(QrisDynamicGenerator.formatTlvTag("59", merchantName))
            append(QrisDynamicGenerator.formatTlvTag("60", merchantCity))
            append(QrisDynamicGenerator.formatTlvTag("61", "10110"))
            append("6304")
        }
        val crc = QrisDynamicGenerator.computeCrc16CcittFalse(body)
        return body + crc
    }

    @Test
    fun crc16CcittFalse_matchesStandardTestVector() {
        assertEquals("29B1", QrisDynamicGenerator.computeCrc16CcittFalse("123456789"))
    }

    @Test
    fun validatePayload_acceptsValidStaticQrisAndExtractsMerchantMetadata() {
        val staticQris = buildValidSampleQris(poi = "11")
        val validation = QrisDynamicGenerator.validatePayload(staticQris)

        assertTrue(validation.isValid)
        assertEquals("11", validation.pointOfInitiationMethod)
        assertEquals("Kopi Qilo", validation.merchantName)
        assertEquals("Jakarta", validation.merchantCity)
        assertEquals("360", validation.currencyCode)
        assertEquals("ID", validation.countryCode)
        assertEquals(null, validation.existingAmountRupiah)
    }

    @Test
    fun toDynamicQris_setsPoi12InsertsTag54AndRecomputesCrc() {
        val staticQris = buildValidSampleQris(poi = "11", amount = null)
        val result = QrisDynamicGenerator.toDynamicQris(staticQris, 45_000L)

        assertTrue(result.isSuccess)
        val dynamicQris = result.getOrThrow()

        val revalidation = QrisDynamicGenerator.validatePayload(dynamicQris)
        assertTrue(revalidation.isValid)
        assertEquals("12", revalidation.pointOfInitiationMethod)
        assertEquals(45_000L, revalidation.existingAmountRupiah)

        val tags = QrisDynamicGenerator.parseTlv(dynamicQris).getOrThrow()
        assertEquals("12", tags.first { it.tag == "01" }.value)
        assertEquals("45000", tags.first { it.tag == "54" }.value)
        assertTrue(dynamicQris.contains("540545000"))

        val expectedCrc = QrisDynamicGenerator.computeCrc16CcittFalse(dynamicQris.dropLast(4))
        assertEquals(expectedCrc, tags.last().value)
    }

    @Test
    fun toDynamicQris_replacesExistingTag54WithoutDecimals() {
        val existingAmountQris = buildValidSampleQris(poi = "11", amount = "10000")
        val dynamicQris = QrisDynamicGenerator.toDynamicQris(existingAmountQris, 125_500L).getOrThrow()

        val tags = QrisDynamicGenerator.parseTlv(dynamicQris).getOrThrow()
        val amountTags = tags.filter { it.tag == "54" }
        assertEquals(1, amountTags.size)
        assertEquals("125500", amountTags.first().value)
        assertFalse(amountTags.first().value.contains('.'))
        assertTrue(dynamicQris.contains("5406125500"))
        assertTrue(QrisDynamicGenerator.validatePayload(dynamicQris).isValid)
    }

    @Test
    fun validateAndConvert_rejectsCorruptedCrcMalformedTlvAndZeroAmount() {
        val validStatic = buildValidSampleQris()
        val corruptedCrc = validStatic.dropLast(4) + "0000"

        assertFalse(QrisDynamicGenerator.validatePayload(corruptedCrc).isValid)
        assertTrue(QrisDynamicGenerator.toDynamicQris(corruptedCrc, 10_000L).isFailure)
        assertTrue(QrisDynamicGenerator.toDynamicQris("0002", 10_000L).isFailure)
        assertTrue(QrisDynamicGenerator.toDynamicQris("hello-world", 10_000L).isFailure)
        assertTrue(QrisDynamicGenerator.toDynamicQris(validStatic, 0L).isFailure)
        assertTrue(QrisDynamicGenerator.toDynamicQris(validStatic, -5000L).isFailure)
    }

    @Test
    fun zxingBitMatrix_roundTripEncodesAndDecodesDynamicQris() {
        val staticQris = buildValidSampleQris(poi = "11")
        val dynamicQris = QrisDynamicGenerator.toDynamicQris(staticQris, 78_000L).getOrThrow()

        val bitMatrix = QrisDynamicGenerator.generateQrBitMatrix(dynamicQris, 360)
        assertNotNull(bitMatrix)

        val luminanceSource = BitMatrixLuminanceSource(bitMatrix)
        val decoded = MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(luminanceSource)))
        assertEquals(BarcodeFormat.QR_CODE, decoded.barcodeFormat)
        assertEquals(dynamicQris, decoded.text)
    }

    private class BitMatrixLuminanceSource(private val matrix: BitMatrix) :
        LuminanceSource(matrix.width, matrix.height) {

        private val luminance: ByteArray = ByteArray(matrix.width * matrix.height).apply {
            for (y in 0 until matrix.height) {
                val offset = y * matrix.width
                for (x in 0 until matrix.width) {
                    this[offset + x] = if (matrix.get(x, y)) 0 else 255.toByte()
                }
            }
        }

        override fun getRow(y: Int, row: ByteArray?): ByteArray {
            val w = width
            val out = if (row != null && row.size >= w) row else ByteArray(w)
            System.arraycopy(luminance, y * w, out, 0, w)
            return out
        }

        override fun getMatrix(): ByteArray = luminance
    }
}
