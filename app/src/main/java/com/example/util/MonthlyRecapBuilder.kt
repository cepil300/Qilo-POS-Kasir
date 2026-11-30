package com.example.util

import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.local.entity.effectiveQris
import com.example.data.local.entity.effectiveTunai
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DailyCashFlowRow(
    val dayOfMonth: Int,
    val isSunday: Boolean,
    val tunai: Long,
    val qris: Long,
    val kasKecilCash: Long,
    val kasKecilQris: Long,
    val total: Long,
    val catatan: String
) {
    val isRedHighlight: Boolean
        get() = isSunday || ((kasKecilCash + kasKecilQris) > 0L && (tunai + qris) == 0L)
}

data class MonthlyCashFlowRecap(
    val monthYearTitle: String,
    val rows: List<DailyCashFlowRow>,
    val totalTunai: Long,
    val totalQris: Long,
    val totalKasKecilCash: Long,
    val totalKasKecilQris: Long,
    val grandTotal: Long
)

object MonthlyRecapBuilder {

    private val indonesiaLocale = Locale("id", "ID")

    fun build(
        year: Int,
        monthZeroBased: Int,
        transaksiList: List<TransaksiWithDetails>,
        pengeluaranList: List<PengeluaranKas>
    ): MonthlyCashFlowRecap {
        val monthCal = Calendar.getInstance(indonesiaLocale).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val monthYearTitle = SimpleDateFormat("MMMM yyyy", indonesiaLocale)
            .format(monthCal.time)
            .uppercase(indonesiaLocale)

        val tunaiByDay = mutableMapOf<Int, Long>()
        val qrisByDay = mutableMapOf<Int, Long>()
        val tempCal = Calendar.getInstance(indonesiaLocale)

        transaksiList.forEach { twd ->
            val t = twd.transaksi
            if (t.isVoid) return@forEach
            tempCal.timeInMillis = t.waktuTransaksi
            if (tempCal.get(Calendar.YEAR) == year && tempCal.get(Calendar.MONTH) == monthZeroBased) {
                val day = tempCal.get(Calendar.DAY_OF_MONTH)
                val tunai = t.effectiveTunai()
                val qris = t.effectiveQris()
                if (tunai > 0L) {
                    tunaiByDay[day] = (tunaiByDay[day] ?: 0L) + tunai
                }
                if (qris > 0L) {
                    qrisByDay[day] = (qrisByDay[day] ?: 0L) + qris
                }
            }
        }

        val kasCashByDay = mutableMapOf<Int, Long>()
        val kasQrisByDay = mutableMapOf<Int, Long>()
        val notesByDay = mutableMapOf<Int, MutableList<String>>()
        pengeluaranList.sortedBy { it.waktu }.forEach { p ->
            tempCal.timeInMillis = p.waktu
            if (tempCal.get(Calendar.YEAR) == year && tempCal.get(Calendar.MONTH) == monthZeroBased) {
                val day = tempCal.get(Calendar.DAY_OF_MONTH)
                val isQris = p.metodePembayaran.equals("QRIS", ignoreCase = true)
                if (isQris) {
                    kasQrisByDay[day] = (kasQrisByDay[day] ?: 0L) + p.nominal
                } else {
                    kasCashByDay[day] = (kasCashByDay[day] ?: 0L) + p.nominal
                }
                val cleanNote = p.keterangan
                    .replace("\r\n", " ")
                    .replace('\n', ' ')
                    .replace('\r', ' ')
                    .trim()
                if (cleanNote.isNotEmpty()) {
                    val labeledNote = if (isQris) "$cleanNote (QRIS)" else cleanNote
                    notesByDay.getOrPut(day) { mutableListOf() }.add(labeledNote)
                }
            }
        }

        var sumTunai = 0L
        var sumQris = 0L
        var sumKasKecilCash = 0L
        var sumKasKecilQris = 0L

        val rows = (1..daysInMonth).map { day ->
            monthCal.set(Calendar.DAY_OF_MONTH, day)
            val isSunday = monthCal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
            val tunai = tunaiByDay[day] ?: 0L
            val qris = qrisByDay[day] ?: 0L
            val kasKecilCash = kasCashByDay[day] ?: 0L
            val kasKecilQris = kasQrisByDay[day] ?: 0L
            val netTotal = (tunai + qris) - (kasKecilCash + kasKecilQris)
            val catatan = notesByDay[day]?.joinToString(", ").orEmpty()

            sumTunai += tunai
            sumQris += qris
            sumKasKecilCash += kasKecilCash
            sumKasKecilQris += kasKecilQris

            DailyCashFlowRow(
                dayOfMonth = day,
                isSunday = isSunday,
                tunai = tunai,
                qris = qris,
                kasKecilCash = kasKecilCash,
                kasKecilQris = kasKecilQris,
                total = netTotal,
                catatan = catatan
            )
        }

        val grandTotal = (sumTunai + sumQris) - (sumKasKecilCash + sumKasKecilQris)

        return MonthlyCashFlowRecap(
            monthYearTitle = monthYearTitle,
            rows = rows,
            totalTunai = sumTunai,
            totalQris = sumQris,
            totalKasKecilCash = sumKasKecilCash,
            totalKasKecilQris = sumKasKecilQris,
            grandTotal = grandTotal
        )
    }
}
