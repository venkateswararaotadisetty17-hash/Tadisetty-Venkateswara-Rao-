package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.MonthlyStats
import com.example.model.ScheduleRow

@Entity(
    tableName = "schedule_rows",
    indices = [Index(value = ["dateKey", "sortOrder"])]
)
data class ScheduleRowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val sortOrder: Int,
    val isDone: Boolean,
    val startTime: String,
    val endTime: String,
    val task: String,
    val category: String,
    val reason: String
)

@Entity(tableName = "template_rows")
data class TemplateRowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sortOrder: Int,
    val startTime: String,
    val endTime: String,
    val task: String,
    val category: String,
    val reason: String
)

data class MonthlyStatsProjection(
    val completedTasks: Int,
    val totalTasks: Int,
    val daysLogged: Int
)

fun MonthlyStatsProjection.toDomain(): MonthlyStats = MonthlyStats(
    completedTasks = completedTasks,
    totalTasks = totalTasks,
    daysLogged = daysLogged
)

fun ScheduleRowEntity.toDomain(): ScheduleRow = ScheduleRow(
    id = id,
    dateKey = dateKey,
    sortOrder = sortOrder,
    isDone = isDone,
    startTime = startTime,
    endTime = endTime,
    task = task,
    category = category,
    reason = reason
)

fun ScheduleRow.toEntity(): ScheduleRowEntity = ScheduleRowEntity(
    id = id,
    dateKey = dateKey,
    sortOrder = sortOrder,
    isDone = isDone,
    startTime = startTime,
    endTime = endTime,
    task = task,
    category = category,
    reason = reason
)
