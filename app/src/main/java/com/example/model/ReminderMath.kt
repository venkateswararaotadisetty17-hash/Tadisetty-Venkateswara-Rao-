package com.example.model

import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pure time parsing and advance alarm trigger math,
 * including exact midnight and month-boundary rollover.
 */
object ReminderMath {

    const val DEFAULT_LEAD_MINUTES = 5
    private const val MINUTES_PER_DAY = 24 * 60

    fun formatTime(hour24: Int, minute: Int): String {
        val h = hour24.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    /**
     * Parses strict 24-hour "HH:mm" into minutes since midnight (0..1439).
     */
    fun parseTimeMinutes(hhmm: String): Int? {
        val trimmed = hhmm.trim()
        val parts = trimmed.split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    fun parseHourMinute(hhmm: String): Pair<Int, Int>? {
        val total = parseTimeMinutes(hhmm) ?: return null
        return (total / 60) to (total % 60)
    }

    /**
     * Computes the exact trigger date and minute-of-day for a lead-time alarm (default 5 minutes).
     */
    fun computeLeadTrigger(
        taskDate: DayDate,
        startTime: String,
        leadMinutes: Int = DEFAULT_LEAD_MINUTES
    ): Pair<DayDate, Int>? {
        val startMinutes = parseTimeMinutes(startTime) ?: return null
        return if (startMinutes < leadMinutes) {
            taskDate.minusDays(1) to (MINUTES_PER_DAY + startMinutes - leadMinutes)
        } else {
            taskDate to (startMinutes - leadMinutes)
        }
    }

    /**
     * Computes the exact wall-clock epoch millisecond timestamp for AlarmManager scheduling,
     * subtracting [leadMinutes] across midnight, month, and year boundaries cleanly.
     */
    fun computeTriggerEpochMillis(
        taskDate: DayDate,
        startTime: String,
        leadMinutes: Int = DEFAULT_LEAD_MINUTES,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long? {
        val (hour, minute) = parseHourMinute(startTime) ?: return null
        val cal = GregorianCalendar(timeZone).apply {
            clear()
            set(taskDate.year, taskDate.month - 1, taskDate.day, hour, minute, 0)
            add(java.util.Calendar.MINUTE, -leadMinutes)
        }
        return cal.timeInMillis
    }

    fun buildAlertKey(row: ScheduleRow): String = "${row.dateKey}|${row.id}|${row.startTime.trim()}"

    /**
     * Finds unchecked rows whose advance alarm trigger matches the current local date & minute
     * and that have not already fired in this session.
     */
    fun findDueReminders(
        nowDate: DayDate,
        nowMinutesOfDay: Int,
        candidateRows: List<ScheduleRow>,
        alreadyTriggeredKeys: Set<String>,
        leadMinutes: Int = DEFAULT_LEAD_MINUTES
    ): List<ScheduleRow> {
        return candidateRows.filter { row ->
            if (row.isDone) return@filter false
            val taskDate = DayDate.parseOrNull(row.dateKey) ?: return@filter false
            val (triggerDate, triggerMinute) = computeLeadTrigger(taskDate, row.startTime, leadMinutes)
                ?: return@filter false
            val key = buildAlertKey(row)
            triggerDate == nowDate &&
                triggerMinute == nowMinutesOfDay &&
                key !in alreadyTriggeredKeys
        }
    }
}
