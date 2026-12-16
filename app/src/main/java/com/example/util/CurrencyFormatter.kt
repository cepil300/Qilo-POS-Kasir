package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object CurrencyFormatter {
    private val indonesiaLocale = Locale("id", "ID")
    private val rupiahFormat = NumberFormat.getNumberInstance(indonesiaLocale)

    fun formatRupiah(amount: Long): String {
        val prefix = if (amount < 0) "-Rp " else "Rp "
        return prefix + rupiahFormat.format(kotlin.math.abs(amount))
    }

    fun formatRupiahCompact(amount: Long): String {
        val prefix = if (amount < 0) "-Rp" else "Rp"
        return prefix + rupiahFormat.format(kotlin.math.abs(amount))
    }

    fun formatRupiah(amount: Double): String {
        val rounded = kotlin.math.round(amount).toLong()
        return formatRupiah(rounded)
    }

    fun formatNumber(value: Double): String {
        val normalized = if (kotlin.math.abs(value) < 1e-6) 0.0 else value
        return if (normalized % 1.0 == 0.0) {
            rupiahFormat.format(normalized.toLong())
        } else {
            String.format(indonesiaLocale, "%.1f", normalized)
        }
    }

    fun formatStok(stok: Double, satuan: String): String {
        val normalizedSatuan = com.example.data.local.entity.BahanSatuan.normalize(satuan)
        return "${formatNumber(stok)} $normalizedSatuan"
    }

    fun formatDateTime(timestamp: Long): String {
        return SimpleDateFormat("dd MMM yyyy, HH:mm", indonesiaLocale).format(Date(timestamp))
    }

    fun formatTimeOnly(timestamp: Long): String {
        return SimpleDateFormat("HH:mm:ss", indonesiaLocale).format(Date(timestamp))
    }

    fun formatHourMinute(timestamp: Long): String {
        return SimpleDateFormat("HH:mm", indonesiaLocale).format(Date(timestamp))
    }

    fun formatDateOnly(timestamp: Long): String {
        return SimpleDateFormat("dd/MM/yyyy", indonesiaLocale).format(Date(timestamp))
    }

    fun formatFullDate(timestamp: Long): String {
        return SimpleDateFormat("dd MMMM yyyy", indonesiaLocale).format(Date(timestamp))
    }

    fun getTodayRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        return dayStart(cal) to dayEnd(cal)
    }

    fun getYesterdayRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        return dayStart(cal) to dayEnd(cal)
    }

    fun getThisWeekRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        }
        val start = dayStart(cal)
        val endCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
        val end = dayEnd(endCal)
        return start to end
    }

    fun getThisMonthRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val start = dayStart(cal)

        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        val end = dayEnd(cal)
        return start to end
    }

    fun getLastMonthRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            add(Calendar.MONTH, -1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val start = dayStart(cal)
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        val end = dayEnd(cal)
        return start to end
    }

    fun getMonthRangeForTimestamp(timestampMillis: Long): Triple<Int, Int, Pair<Long, Long>> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestampMillis
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val year = cal.get(Calendar.YEAR)
        val monthZeroBased = cal.get(Calendar.MONTH)
        val start = dayStart(cal)
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        val end = dayEnd(cal)
        return Triple(year, monthZeroBased, start to end)
    }

    fun formatShortDateRange(startMillis: Long, endMillis: Long): String {
        val fmt = SimpleDateFormat("dd MMM", indonesiaLocale)
        return "${fmt.format(Date(startMillis))} - ${fmt.format(Date(endMillis))}"
    }

    private fun dayStart(cal: Calendar): Long {
        val c = cal.clone() as Calendar
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    private fun dayEnd(cal: Calendar): Long {
        val c = cal.clone() as Calendar
        c.set(Calendar.HOUR_OF_DAY, 23)
        c.set(Calendar.MINUTE, 59)
        c.set(Calendar.SECOND, 59)
        c.set(Calendar.MILLISECOND, 999)
        return c.timeInMillis
    }
}
