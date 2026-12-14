package com.example.util

import kotlin.math.abs

enum class CashRoundingMode(val code: String, val label: String) {
    NEAREST("NEAREST", "Terdekat"),
    DOWN("DOWN", "Ke Bawah"),
    UP("UP", "Ke Atas");

    companion object {
        fun fromCode(raw: String?): CashRoundingMode {
            val clean = raw?.trim().orEmpty()
            return entries.firstOrNull { it.code.equals(clean, ignoreCase = true) } ?: NEAREST
        }
    }
}

data class CashRoundingResult(
    val roundedTotal: Long,
    val pembulatanRupiah: Long
)

object CashRoundingHelper {
    const val STEP_OFF = 0
    const val STEP_100 = 100
    const val STEP_500 = 500

    val AVAILABLE_STEPS = listOf(STEP_OFF, STEP_100, STEP_500)

    fun normalizeStep(raw: Int): Int = when (raw) {
        STEP_100, STEP_500 -> raw
        else -> STEP_OFF
    }

    fun calculate(
        rawTotal: Long,
        metodePembayaran: String,
        step: Int,
        modeCode: String = CashRoundingMode.NEAREST.code
    ): CashRoundingResult {
        val cleanTotal = rawTotal.coerceAtLeast(0L)
        val normalizedStep = normalizeStep(step)
        val isCashOnly = metodePembayaran.trim().equals("Tunai", ignoreCase = true)
        if (!isCashOnly || normalizedStep <= 0 || cleanTotal == 0L) {
            return CashRoundingResult(roundedTotal = cleanTotal, pembulatanRupiah = 0L)
        }

        val stepLong = normalizedStep.toLong()
        val remainder = cleanTotal % stepLong
        if (remainder == 0L) {
            return CashRoundingResult(roundedTotal = cleanTotal, pembulatanRupiah = 0L)
        }

        val rounded = when (CashRoundingMode.fromCode(modeCode)) {
            CashRoundingMode.DOWN -> (cleanTotal - remainder).coerceAtLeast(0L)
            CashRoundingMode.UP -> cleanTotal + (stepLong - remainder)
            CashRoundingMode.NEAREST -> {
                if (remainder * 2L >= stepLong) {
                    cleanTotal + (stepLong - remainder)
                } else {
                    (cleanTotal - remainder).coerceAtLeast(0L)
                }
            }
        }

        return CashRoundingResult(
            roundedTotal = rounded,
            pembulatanRupiah = rounded - cleanTotal
        )
    }

    fun formatSignedRupiah(amount: Long): String {
        return when {
            amount > 0L -> "+${CurrencyFormatter.formatRupiah(amount)}"
            amount < 0L -> "-${CurrencyFormatter.formatRupiah(abs(amount))}"
            else -> CurrencyFormatter.formatRupiah(0L)
        }
    }
}
