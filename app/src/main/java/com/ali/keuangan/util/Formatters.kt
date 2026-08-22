package com.ali.keuangan.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object Formatters {
    private val rupiahFormat: NumberFormat =
        NumberFormat.getCurrencyInstance(Locale("in", "ID")).apply {
            maximumFractionDigits = 0
        }

    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale("in", "ID"))
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("in", "ID"))

    fun rupiah(amount: Long): String = rupiahFormat.format(amount)

    fun date(epochMillis: Long): String = dateFormat.format(epochMillis)

    fun dateTime(epochMillis: Long): String = dateTimeFormat.format(epochMillis)

    /** Rentang awal-akhir hari untuk bulan yang berisi [epochMillis]. */
    fun monthRange(epochMillis: Long): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.timeInMillis = epochMillis
        cal.set(Calendar.DAY_OF_MONTH, 1)
        setStartOfDay(cal)
        val start = cal.timeInMillis

        cal.add(Calendar.MONTH, 1)
        cal.add(Calendar.MILLISECOND, -1)
        val end = cal.timeInMillis
        return start to end
    }

    fun monthLabel(epochMillis: Long): String {
        val fmt = SimpleDateFormat("MMMM yyyy", Locale("in", "ID"))
        return fmt.format(epochMillis).replaceFirstChar { it.uppercase() }
    }

    private fun setStartOfDay(cal: Calendar) {
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
    }
}
