package com.example.model

import com.squareup.moshi.JsonClass

enum class PresetCategory(val label: String) {
    STUDY("Study"),
    CODING("Coding"),
    GYM("Gym"),
    PERSONAL("Personal"),
    ROUTINE("Routine");

    companion object {
        val allLabels: List<String> = entries.map { it.label }

        fun matchOrNull(label: String): PresetCategory? =
            entries.firstOrNull { it.label.equals(label.trim(), ignoreCase = true) }
    }
}

enum class EditableColumn {
    TASK,
    REASON
}

enum class TimeField {
    START,
    END
}

data class FocusedCell(
    val rowId: Long,
    val column: EditableColumn
)

data class ScheduleRow(
    val id: Long = 0L,
    val dateKey: String,
    val sortOrder: Int,
    val isDone: Boolean = false,
    val startTime: String = "", // 24h "HH:mm" or ""
    val endTime: String = "",   // 24h "HH:mm" or ""
    val task: String = "",
    val category: String = PresetCategory.STUDY.label,
    val reason: String = ""
)

data class MonthlyStats(
    val completedTasks: Int = 0,
    val totalTasks: Int = 0,
    val daysLogged: Int = 0
) {
    val completionFraction: Float
        get() = if (totalTasks == 0) 0f else completedTasks.toFloat() / totalTasks.toFloat()

    val completionPercent: Int
        get() = if (totalTasks == 0) 0 else kotlin.math.round(completionFraction * 100f).toInt()
}

enum class AlertSoundMode {
    LOUD_ALARM,
    GENTLE_CHIME;

    companion object {
        fun fromName(raw: String?): AlertSoundMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LOUD_ALARM
    }
}

data class TaskReminderAlert(
    val alertKey: String,
    val rowId: Long,
    val taskTitle: String,
    val startTime: String,
    val reason: String,
    val leadMinutes: Int = ReminderMath.DEFAULT_LEAD_MINUTES,
    val soundMode: AlertSoundMode = AlertSoundMode.LOUD_ALARM
)

@JsonClass(generateAdapter = true)
data class BackupPayload(
    val schemaVersion: Int = 2,
    val exportedAtMillis: Long,
    val days: Map<String, List<BackupScheduleRow>>,
    val defaultTemplate: List<BackupTemplateRow> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BackupScheduleRow(
    val sortOrder: Int = 0,
    val isDone: Boolean = false,
    val startTime: String = "",
    val endTime: String = "",
    val task: String = "",
    val category: String = PresetCategory.PERSONAL.label,
    val reason: String = "",
    // Optional legacy v1 fields for seamless backward-compatible JSON import
    val timeSlot: String? = null,
    val notes: String? = null
)

@JsonClass(generateAdapter = true)
data class BackupTemplateRow(
    val sortOrder: Int = 0,
    val startTime: String = "",
    val endTime: String = "",
    val task: String = "",
    val category: String = PresetCategory.PERSONAL.label,
    val reason: String = "",
    val timeSlot: String? = null,
    val notes: String? = null
)
