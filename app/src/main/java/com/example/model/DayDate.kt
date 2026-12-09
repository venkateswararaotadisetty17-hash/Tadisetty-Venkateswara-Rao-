package com.example.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

/**
 * Lightweight, API 24+ safe calendar date keyed as YYYY-MM-DD.
 */
data class DayDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<DayDate> {

    val key: String
        get() = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    val monthPrefix: String
        get() = String.format(Locale.US, "%04d-%02d", year, month)

    fun plusDays(days: Int): DayDate {
        val cal = GregorianCalendar(year, month - 1, day)
        cal.add(Calendar.DAY_OF_MONTH, days)
        return DayDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun minusDays(days: Int): DayDate = plusDays(-days)

    fun toUtcEpochMillis(): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(year, month - 1, day, 0, 0, 0)
        return cal.timeInMillis
    }

    fun formatDisplay(locale: Locale = Locale.getDefault()): String {
        val cal = GregorianCalendar(year, month - 1, day)
        val formatter = SimpleDateFormat("EEE, MMM d", locale)
        return formatter.format(cal.time)
    }

    fun formatMonthYear(locale: Locale = Locale.getDefault()): String {
        val cal = GregorianCalendar(year, month - 1, day)
        val formatter = SimpleDateFormat("MMM yyyy", locale)
        return formatter.format(cal.time)
    }

    fun formatFullWithYear(locale: Locale = Locale.getDefault()): String {
        val cal = GregorianCalendar(year, month - 1, day)
        val formatter = SimpleDateFormat("EEE, MMM d, yyyy", locale)
        return formatter.format(cal.time)
    }

    override fun compareTo(other: DayDate): Int = key.compareTo(other.key)

    companion object {
        fun today(): DayDate {
            val cal = Calendar.getInstance()
            return DayDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun fromUtcEpochMillis(millis: Long): DayDate {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            cal.timeInMillis = millis
            return DayDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun parseOrNull(dateKey: String): DayDate? {
            val parts = dateKey.trim().split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (y !in 1970..2200 || m !in 1..12 || d !in 1..31) return null
            val cal = GregorianCalendar(y, m - 1, d)
            if (cal.get(Calendar.YEAR) != y ||
                cal.get(Calendar.MONTH) + 1 != m ||
                cal.get(Calendar.DAY_OF_MONTH) != d
            ) {
                return null
            }
            return DayDate(y, m, d)
        }
    }
}
