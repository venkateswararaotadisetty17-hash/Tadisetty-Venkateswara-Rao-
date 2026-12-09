package com.example.data

import com.example.model.BackupPayload
import com.example.model.BackupScheduleRow
import com.example.model.BackupTemplateRow
import com.example.model.DayDate
import com.example.model.PresetCategory
import com.example.model.ReminderMath
import com.example.model.ScheduleRow
import com.squareup.moshi.Moshi

/**
 * Pure, offline RFC 4180 CSV and Moshi JSON backup serializer/deserializer.
 */
object BackupCodec {

    private val moshi: Moshi = Moshi.Builder().build()
    private val payloadAdapter = moshi.adapter(BackupPayload::class.java).indent("  ")

    fun exportDayToCsv(dateKey: String, rows: List<ScheduleRow>): String {
        val builder = StringBuilder()
        // Include UTF-8 BOM so Microsoft Excel opens UTF-8 punctuation cleanly.
        builder.append('\uFEFF')
        builder.appendLine("Date,Done,Start Time,End Time,Task / Activity,Category,Reason / Why")
        rows.forEach { row ->
            val fields = listOf(
                dateKey,
                if (row.isDone) "Done" else "Pending",
                row.startTime,
                row.endTime,
                row.task,
                row.category,
                row.reason
            )
            builder.appendLine(fields.joinToString(",") { escapeCsvField(it) })
        }
        return builder.toString()
    }

    private fun escapeCsvField(value: String): String {
        val sanitized = value.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        val needsQuotes = sanitized.any { it == ',' || it == '"' || it == '\t' }
        return if (needsQuotes) {
            "\"${sanitized.replace("\"", "\"\"")}\""
        } else {
            sanitized
        }
    }

    fun exportToJson(
        allRows: List<ScheduleRow>,
        templateRows: List<BackupTemplateRow>,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val groupedDays = allRows
            .groupBy { it.dateKey }
            .toSortedMap()
            .mapValues { (_, dayRows) ->
                dayRows.sortedBy { it.sortOrder }.mapIndexed { index, row ->
                    BackupScheduleRow(
                        sortOrder = index,
                        isDone = row.isDone,
                        startTime = row.startTime,
                        endTime = row.endTime,
                        task = row.task,
                        category = row.category,
                        reason = row.reason
                    )
                }
            }

        val payload = BackupPayload(
            schemaVersion = 2,
            exportedAtMillis = nowMillis,
            days = groupedDays,
            defaultTemplate = templateRows
        )
        return payloadAdapter.toJson(payload)
    }

    fun importFromJson(rawJson: String): Result<BackupPayload> {
        return runCatching {
            val trimmed = rawJson.trim().removePrefix("\uFEFF")
            if (trimmed.isEmpty()) {
                error("Backup file is empty.")
            }
            val parsed = payloadAdapter.fromJson(trimmed)
                ?: error("Unrecognized JSON backup structure.")
            if (parsed.schemaVersion <= 0) {
                error("Unsupported backup version.")
            }
            val validatedDays = buildMap<String, List<BackupScheduleRow>> {
                parsed.days.forEach { (dateKey, rows) ->
                    if (DayDate.parseOrNull(dateKey) != null) {
                        put(
                            dateKey,
                            rows.mapIndexed { idx, r ->
                                r.copy(
                                    sortOrder = idx,
                                    startTime = normalizeTimeOrEmpty(r.startTime),
                                    endTime = normalizeTimeOrEmpty(r.endTime),
                                    category = r.category.ifBlank { PresetCategory.PERSONAL.label },
                                    reason = r.reason.ifBlank { r.notes.orEmpty() },
                                    timeSlot = null,
                                    notes = null
                                )
                            }
                        )
                    }
                }
            }
            val validatedTemplates = parsed.defaultTemplate.mapIndexed { idx, t ->
                t.copy(
                    sortOrder = idx,
                    startTime = normalizeTimeOrEmpty(t.startTime),
                    endTime = normalizeTimeOrEmpty(t.endTime),
                    category = t.category.ifBlank { PresetCategory.PERSONAL.label },
                    reason = t.reason.ifBlank { t.notes.orEmpty() },
                    timeSlot = null,
                    notes = null
                )
            }
            parsed.copy(
                schemaVersion = 2,
                days = validatedDays,
                defaultTemplate = validatedTemplates
            )
        }
    }

    private fun normalizeTimeOrEmpty(raw: String): String {
        val parsed = ReminderMath.parseHourMinute(raw) ?: return ""
        return ReminderMath.formatTime(parsed.first, parsed.second)
    }
}
