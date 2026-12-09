package com.example

import com.example.data.BackupCodec
import com.example.model.BackupTemplateRow
import com.example.model.DayDate
import com.example.model.MonthlyStats
import com.example.model.ReminderMath
import com.example.model.ScheduleRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DayGridLogicTest {

    @Test
    fun dayDateMathMonthPrefixAndUtcRoundTrip() {
        val date = DayDate(2024, 2, 28)
        assertEquals("2024-02", date.monthPrefix)
        assertEquals("2024-02-29", date.plusDays(1).key)
        assertEquals("2024-03-01", date.plusDays(2).key)
        assertEquals("2024-02-27", date.minusDays(1).key)

        val roundTripped = DayDate.fromUtcEpochMillis(date.toUtcEpochMillis())
        assertEquals(date, roundTripped)
        assertNotNull(DayDate.parseOrNull("2026-12-07"))
        assertNull(DayDate.parseOrNull("2026-02-30"))
    }

    @Test
    fun reminderMathHandlesFiveMinuteLeadAndMidnightEdgeCases() {
        val dec7 = DayDate(2026, 12, 7)
        val dec8 = DayDate(2026, 12, 8)

        // 07:00 coding task triggers at 06:55 (415 minutes) on the same day
        val standardTrigger = ReminderMath.computeLeadTrigger(dec7, "07:00")
        assertEquals(dec7 to (6 * 60 + 55), standardTrigger)

        // 00:00 on Dec 8 triggers at 23:59 (1m), 23:55 (5m), and 23:50 (10m) on Dec 7
        assertEquals(dec7 to (23 * 60 + 59), ReminderMath.computeLeadTrigger(dec8, "00:00", leadMinutes = 1))
        assertEquals(dec7 to (23 * 60 + 55), ReminderMath.computeLeadTrigger(dec8, "00:00", leadMinutes = 5))
        assertEquals(dec7 to (23 * 60 + 50), ReminderMath.computeLeadTrigger(dec8, "00:00", leadMinutes = 10))

        // 00:03 on Dec 8 triggers at 23:58 (1438 minutes) on Dec 7 for default 5m lead
        val earlyMorningTrigger = ReminderMath.computeLeadTrigger(dec8, "00:03")
        assertEquals(dec7 to (23 * 60 + 58), earlyMorningTrigger)

        val rows = listOf(
            ScheduleRow(
                id = 1L,
                dateKey = "2026-12-07",
                sortOrder = 0,
                isDone = false,
                startTime = "07:00",
                task = "Coding Sprint",
                category = "Coding",
                reason = "Start on time"
            ),
            ScheduleRow(
                id = 2L,
                dateKey = "2026-12-07",
                sortOrder = 1,
                isDone = true,
                startTime = "07:00",
                task = "Already Done Task",
                category = "Routine"
            ),
            ScheduleRow(
                id = 3L,
                dateKey = "2026-12-08",
                sortOrder = 2,
                isDone = false,
                startTime = "00:00",
                task = "Midnight Deployment",
                category = "Coding",
                reason = "Low traffic window"
            )
        )

        val dueAt0655 = ReminderMath.findDueReminders(
            nowDate = dec7,
            nowMinutesOfDay = 6 * 60 + 55,
            candidateRows = rows,
            alreadyTriggeredKeys = emptySet()
        )
        assertEquals(1, dueAt0655.size)
        assertEquals(1L, dueAt0655.first().id)

        // Deduplication prevents re-triggering within the same minute
        val firedKeys = setOf(ReminderMath.buildAlertKey(dueAt0655.first()))
        val dueSecondPass = ReminderMath.findDueReminders(
            nowDate = dec7,
            nowMinutesOfDay = 6 * 60 + 55,
            candidateRows = rows,
            alreadyTriggeredKeys = firedKeys
        )
        assertTrue(dueSecondPass.isEmpty())

        // Midnight rollover check at 23:55 on Dec 7 triggers Dec 8 00:00 task
        val dueAt2355 = ReminderMath.findDueReminders(
            nowDate = dec7,
            nowMinutesOfDay = 23 * 60 + 55,
            candidateRows = rows,
            alreadyTriggeredKeys = emptySet()
        )
        assertEquals(1, dueAt2355.size)
        assertEquals(3L, dueAt2355.first().id)
    }

    @Test
    fun computeTriggerEpochMillisHandlesSameDayMidnightAndMonthRollover() {
        val utc = java.util.TimeZone.getTimeZone("UTC")

        // 07:00 on 2026-12-07 with 5m lead -> 06:55 on 2026-12-07
        val morningMillis = ReminderMath.computeTriggerEpochMillis(
            taskDate = DayDate(2026, 12, 7),
            startTime = "07:00",
            leadMinutes = 5,
            timeZone = utc
        )
        assertNotNull(morningMillis)
        val morningCal = java.util.Calendar.getInstance(utc).apply { timeInMillis = morningMillis!! }
        assertEquals(2026, morningCal.get(java.util.Calendar.YEAR))
        assertEquals(11, morningCal.get(java.util.Calendar.MONTH)) // 0-indexed Dec
        assertEquals(7, morningCal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(6, morningCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(55, morningCal.get(java.util.Calendar.MINUTE))

        // 00:02 on 2026-12-01 with 5m lead -> 23:57 on 2026-11-30
        val monthBoundaryMillis = ReminderMath.computeTriggerEpochMillis(
            taskDate = DayDate(2026, 12, 1),
            startTime = "00:02",
            leadMinutes = 5,
            timeZone = utc
        )
        assertNotNull(monthBoundaryMillis)
        val prevMonthCal = java.util.Calendar.getInstance(utc).apply { timeInMillis = monthBoundaryMillis!! }
        assertEquals(2026, prevMonthCal.get(java.util.Calendar.YEAR))
        assertEquals(10, prevMonthCal.get(java.util.Calendar.MONTH)) // 0-indexed Nov
        assertEquals(30, prevMonthCal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(23, prevMonthCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(57, prevMonthCal.get(java.util.Calendar.MINUTE))

        // 00:00 on 2026-01-01 with 1m lead -> 23:59 on 2025-12-31
        val yearBoundaryMillis = ReminderMath.computeTriggerEpochMillis(
            taskDate = DayDate(2026, 1, 1),
            startTime = "00:00",
            leadMinutes = 1,
            timeZone = utc
        )
        assertNotNull(yearBoundaryMillis)
        val prevYearCal = java.util.Calendar.getInstance(utc).apply { timeInMillis = yearBoundaryMillis!! }
        assertEquals(2025, prevYearCal.get(java.util.Calendar.YEAR))
        assertEquals(11, prevYearCal.get(java.util.Calendar.MONTH))
        assertEquals(31, prevYearCal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(23, prevYearCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(59, prevYearCal.get(java.util.Calendar.MINUTE))
    }

    @Test
    fun monthlyStatsCalculatesRoundedPercentageSafely() {
        assertEquals(0, MonthlyStats(0, 0, 0).completionPercent)
        assertEquals(67, MonthlyStats(completedTasks = 10, totalTasks = 15, daysLogged = 3).completionPercent)
        assertEquals(100, MonthlyStats(completedTasks = 8, totalTasks = 8, daysLogged = 2).completionPercent)
    }

    @Test
    fun csvExportIncludesStartEndAndEscapedReason() {
        val rows = listOf(
            ScheduleRow(
                id = 1L,
                dateKey = "2026-12-07",
                sortOrder = 0,
                isDone = true,
                startTime = "07:00",
                endTime = "08:30",
                task = "Study, \"Deep Work\"",
                category = "Study",
                reason = "Prepare for review, part 1"
            )
        )
        val csv = BackupCodec.exportDayToCsv("2026-12-07", rows)
        assertTrue(csv.contains("Date,Done,Start Time,End Time,Task / Activity,Category,Reason / Why"))
        assertTrue(csv.contains("07:00,08:30"))
        assertTrue(csv.contains("\"Study, \"\"Deep Work\"\"\""))
        assertTrue(csv.contains("\"Prepare for review, part 1\""))
    }

    @Test
    fun jsonBackupRoundTripsV2AndImportsLegacyV1() {
        val rows = listOf(
            ScheduleRow(
                id = 1L,
                dateKey = "2026-12-07",
                sortOrder = 0,
                isDone = true,
                startTime = "09:00",
                endTime = "10:30",
                task = "Coding Sprint",
                category = "Coding",
                reason = "Ship offline reminders"
            )
        )
        val template = listOf(
            BackupTemplateRow(
                sortOrder = 0,
                startTime = "06:30",
                endTime = "07:30",
                task = "Gym",
                category = "Gym",
                reason = "Morning energy"
            )
        )

        val json = BackupCodec.exportToJson(rows, template, nowMillis = 123456L)
        val decoded = BackupCodec.importFromJson(json).getOrThrow()

        assertEquals(2, decoded.schemaVersion)
        assertEquals("09:00", decoded.days["2026-12-07"]?.first()?.startTime)
        assertEquals("Ship offline reminders", decoded.days["2026-12-07"]?.first()?.reason)
        assertEquals("06:30", decoded.defaultTemplate.first().startTime)

        val legacyV1 = """
            {
              "schemaVersion": 1,
              "exportedAtMillis": 1000,
              "days": {
                "2026-12-06": [
                  {
                    "sortOrder": 0,
                    "isDone": false,
                    "task": "Old Task",
                    "category": "Routine",
                    "notes": "Migrated reason"
                  }
                ]
              }
            }
        """.trimIndent()
        val migrated = BackupCodec.importFromJson(legacyV1).getOrThrow()
        assertEquals("Migrated reason", migrated.days["2026-12-06"]?.first()?.reason)
    }
}
