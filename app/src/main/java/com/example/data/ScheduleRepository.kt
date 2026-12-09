package com.example.data

import com.example.data.local.ScheduleDao
import com.example.data.local.ScheduleRowEntity
import com.example.data.local.TemplateRowEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.model.AlertSoundMode
import com.example.model.BackupPayload
import com.example.model.BackupTemplateRow
import com.example.model.DayDate
import com.example.model.MonthlyStats
import com.example.model.PresetCategory
import com.example.model.ScheduleRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class ImportSummary(
    val totalTasks: Int,
    val totalDays: Int
)

class ScheduleRepository(
    private val dao: ScheduleDao,
    private val prefs: UserPreferencesRepository
) {
    val isDarkMode: Flow<Boolean> = prefs.isDarkMode

    val notificationsEnabled: Flow<Boolean> = prefs.notificationsEnabled

    val alertLeadMinutes: Flow<Int> = prefs.alertLeadMinutes

    val alertSoundMode: Flow<AlertSoundMode> = prefs.alertSoundMode

    val hasDefaultTemplate: Flow<Boolean> = dao.observeTemplateCount().map { it > 0 }

    fun observeRowsForDate(dateKey: String): Flow<List<ScheduleRow>> =
        dao.observeRowsForDate(dateKey).map { entities -> entities.map { it.toDomain() } }

    fun observeMonthlyStats(monthPrefix: String): Flow<MonthlyStats> =
        dao.observeMonthlyStats(monthPrefix).map { it.toDomain() }

    suspend fun getUpcomingScheduledRows(fromDate: DayDate): List<ScheduleRow> {
        return dao.getUpcomingScheduledRows(fromDate.key).map { it.toDomain() }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        prefs.setDarkMode(enabled)
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        prefs.setNotificationsEnabled(enabled)
    }

    suspend fun setAlertLeadMinutes(minutes: Int) {
        prefs.setAlertLeadMinutes(minutes)
    }

    suspend fun setAlertSoundMode(mode: AlertSoundMode) {
        prefs.setAlertSoundMode(mode)
    }

    suspend fun seedInitialSampleIfNeeded(today: DayDate) {
        if (prefs.hasSeededInitialRoutine()) return
        val existing = dao.getRowsForDate(today.key)
        if (existing.isEmpty()) {
            val sampleRows = defaultSampleRoutine(today.key)
            dao.insertRows(sampleRows)
            dao.saveTemplate(
                sampleRows.map { row ->
                    TemplateRowEntity(
                        sortOrder = row.sortOrder,
                        startTime = row.startTime,
                        endTime = row.endTime,
                        task = row.task,
                        category = row.category,
                        reason = row.reason
                    )
                }
            )
        }
        prefs.markInitialRoutineSeeded()
    }

    suspend fun addRow(
        dateKey: String,
        startTime: String = "",
        endTime: String = "",
        task: String = "",
        category: String = PresetCategory.STUDY.label,
        reason: String = ""
    ): Long {
        val nextSort = dao.getMaxSortOrder(dateKey) + 1
        return dao.insertRow(
            ScheduleRowEntity(
                dateKey = dateKey,
                sortOrder = nextSort,
                isDone = false,
                startTime = startTime,
                endTime = endTime,
                task = task,
                category = category,
                reason = reason
            )
        )
    }

    suspend fun restoreRow(row: ScheduleRow): Long {
        return dao.insertRow(row.copy(id = 0L).toEntity())
    }

    suspend fun updateRow(row: ScheduleRow) {
        dao.updateRow(row.toEntity())
    }

    suspend fun deleteRow(rowId: Long) {
        dao.deleteRowById(rowId)
    }

    suspend fun clearDay(dateKey: String) {
        dao.deleteRowsForDate(dateKey)
    }

    suspend fun moveRowUp(dateKey: String, rowId: Long) {
        val rows = dao.getRowsForDate(dateKey)
        val index = rows.indexOfFirst { it.id == rowId }
        if (index <= 0) return
        val normalized = normalizeSortOrders(rows)
        dao.swapRowOrders(normalized[index - 1], normalized[index])
    }

    suspend fun moveRowDown(dateKey: String, rowId: Long) {
        val rows = dao.getRowsForDate(dateKey)
        val index = rows.indexOfFirst { it.id == rowId }
        if (index < 0 || index >= rows.lastIndex) return
        val normalized = normalizeSortOrders(rows)
        dao.swapRowOrders(normalized[index], normalized[index + 1])
    }

    private suspend fun normalizeSortOrders(rows: List<ScheduleRowEntity>): List<ScheduleRowEntity> {
        val hasDuplicateOrUnordered = rows.mapIndexed { idx, row -> row.sortOrder != idx }.any { it }
        if (!hasDuplicateOrUnordered) return rows
        val reindexed = rows.mapIndexed { idx, row -> row.copy(sortOrder = idx) }
        dao.updateRows(reindexed)
        return reindexed
    }

    suspend fun copyYesterdayInto(targetDate: DayDate): Int {
        val yesterdayKey = targetDate.minusDays(1).key
        val sourceRows = dao.getRowsForDate(yesterdayKey)
        if (sourceRows.isEmpty()) return 0
        val baseOrder = dao.getMaxSortOrder(targetDate.key) + 1
        val cloned = sourceRows.mapIndexed { idx, row ->
            ScheduleRowEntity(
                dateKey = targetDate.key,
                sortOrder = baseOrder + idx,
                isDone = false,
                startTime = row.startTime,
                endTime = row.endTime,
                task = row.task,
                category = row.category,
                reason = row.reason
            )
        }
        dao.insertRows(cloned)
        return cloned.size
    }

    suspend fun saveDateAsDefaultTemplate(dateKey: String): Int {
        val rows = dao.getRowsForDate(dateKey)
        if (rows.isEmpty()) return 0
        val templateRows = rows.mapIndexed { idx, row ->
            TemplateRowEntity(
                sortOrder = idx,
                startTime = row.startTime,
                endTime = row.endTime,
                task = row.task,
                category = row.category,
                reason = row.reason
            )
        }
        dao.saveTemplate(templateRows)
        return templateRows.size
    }

    suspend fun applyDefaultTemplateTo(dateKey: String): Int {
        val template = dao.getTemplateRows()
        if (template.isEmpty()) return 0
        val baseOrder = dao.getMaxSortOrder(dateKey) + 1
        val cloned = template.mapIndexed { idx, row ->
            ScheduleRowEntity(
                dateKey = dateKey,
                sortOrder = baseOrder + idx,
                isDone = false,
                startTime = row.startTime,
                endTime = row.endTime,
                task = row.task,
                category = row.category,
                reason = row.reason
            )
        }
        dao.insertRows(cloned)
        return cloned.size
    }

    suspend fun exportDayCsv(dateKey: String): String {
        val rows = dao.getRowsForDate(dateKey).map { it.toDomain() }
        return BackupCodec.exportDayToCsv(dateKey, rows)
    }

    suspend fun exportAllJson(): Pair<String, Int> {
        val allRows = dao.getAllRows().map { it.toDomain() }
        val templates = dao.getTemplateRows().mapIndexed { idx, row ->
            BackupTemplateRow(
                sortOrder = idx,
                startTime = row.startTime,
                endTime = row.endTime,
                task = row.task,
                category = row.category,
                reason = row.reason
            )
        }
        val json = BackupCodec.exportToJson(allRows, templates)
        return json to allRows.size
    }

    suspend fun importBackupJson(rawJson: String): Result<ImportSummary> {
        val parsedResult = BackupCodec.importFromJson(rawJson)
        val payload: BackupPayload = parsedResult.getOrElse { return Result.failure(it) }

        val scheduleEntities = buildList {
            payload.days.forEach { (dateKey, dayRows) ->
                dayRows.forEachIndexed { idx, row ->
                    add(
                        ScheduleRowEntity(
                            dateKey = dateKey,
                            sortOrder = idx,
                            isDone = row.isDone,
                            startTime = row.startTime,
                            endTime = row.endTime,
                            task = row.task,
                            category = row.category,
                            reason = row.reason
                        )
                    )
                }
            }
        }
        val templateEntities = payload.defaultTemplate.mapIndexed { idx, row ->
            TemplateRowEntity(
                sortOrder = idx,
                startTime = row.startTime,
                endTime = row.endTime,
                task = row.task,
                category = row.category,
                reason = row.reason
            )
        }
        dao.replaceAllData(scheduleEntities, templateEntities)
        return Result.success(
            ImportSummary(
                totalTasks = scheduleEntities.size,
                totalDays = payload.days.size
            )
        )
    }

    private fun defaultSampleRoutine(dateKey: String): List<ScheduleRowEntity> = listOf(
        ScheduleRowEntity(
            dateKey = dateKey,
            sortOrder = 0,
            isDone = true,
            startTime = "06:30",
            endTime = "07:30",
            task = "Morning Strength & Mobility",
            category = PresetCategory.GYM.label,
            reason = "Build energy and posture before desk work"
        ),
        ScheduleRowEntity(
            dateKey = dateKey,
            sortOrder = 1,
            isDone = true,
            startTime = "08:00",
            endTime = "08:45",
            task = "Daily Reset & Top 3 Plan",
            category = PresetCategory.ROUTINE.label,
            reason = "Lock priorities so the morning stays focused"
        ),
        ScheduleRowEntity(
            dateKey = dateKey,
            sortOrder = 2,
            isDone = false,
            startTime = "09:00",
            endTime = "11:30",
            task = "Deep Coding Sprint",
            category = PresetCategory.CODING.label,
            reason = "Ship offline sync feature without context switching"
        ),
        ScheduleRowEntity(
            dateKey = dateKey,
            sortOrder = 3,
            isDone = false,
            startTime = "14:00",
            endTime = "15:30",
            task = "System Design & Algorithms",
            category = PresetCategory.STUDY.label,
            reason = "Strengthen distributed caching fundamentals"
        ),
        ScheduleRowEntity(
            dateKey = dateKey,
            sortOrder = 4,
            isDone = false,
            startTime = "18:00",
            endTime = "19:00",
            task = "Evening Walk & Decompress",
            category = PresetCategory.PERSONAL.label,
            reason = "Clear mental fatigue after screen hours"
        ),
        ScheduleRowEntity(
            dateKey = dateKey,
            sortOrder = 5,
            isDone = false,
            startTime = "21:30",
            endTime = "22:15",
            task = "Shutdown Review & Reading",
            category = PresetCategory.ROUTINE.label,
            reason = "Log any missed reasons and prep tomorrow"
        )
    )
}
