package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedule_rows WHERE dateKey = :dateKey ORDER BY sortOrder ASC, id ASC")
    fun observeRowsForDate(dateKey: String): Flow<List<ScheduleRowEntity>>

    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN isDone = 1 THEN 1 ELSE 0 END), 0) AS completedTasks,
            COUNT(*) AS totalTasks,
            COUNT(DISTINCT dateKey) AS daysLogged
        FROM schedule_rows
        WHERE dateKey LIKE :monthPrefix || '%'
        """
    )
    fun observeMonthlyStats(monthPrefix: String): Flow<MonthlyStatsProjection>

    @Query(
        """
        SELECT * FROM schedule_rows
        WHERE dateKey >= :fromDateKey
          AND isDone = 0
          AND startTime != ''
        ORDER BY dateKey ASC, sortOrder ASC
        """
    )
    suspend fun getUpcomingScheduledRows(fromDateKey: String): List<ScheduleRowEntity>

    @Query("SELECT * FROM schedule_rows WHERE id = :id LIMIT 1")
    suspend fun getRowById(id: Long): ScheduleRowEntity?

    @Query("UPDATE schedule_rows SET isDone = 1 WHERE id = :id")
    suspend fun markRowDone(id: Long)

    @Query("SELECT * FROM schedule_rows WHERE dateKey = :dateKey ORDER BY sortOrder ASC, id ASC")
    suspend fun getRowsForDate(dateKey: String): List<ScheduleRowEntity>

    @Query("SELECT * FROM schedule_rows ORDER BY dateKey ASC, sortOrder ASC, id ASC")
    suspend fun getAllRows(): List<ScheduleRowEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM schedule_rows WHERE dateKey = :dateKey")
    suspend fun getMaxSortOrder(dateKey: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRow(row: ScheduleRowEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRows(rows: List<ScheduleRowEntity>)

    @Update
    suspend fun updateRow(row: ScheduleRowEntity)

    @Update
    suspend fun updateRows(rows: List<ScheduleRowEntity>)

    @Query("DELETE FROM schedule_rows WHERE id = :id")
    suspend fun deleteRowById(id: Long)

    @Query("DELETE FROM schedule_rows WHERE dateKey = :dateKey")
    suspend fun deleteRowsForDate(dateKey: String)

    @Query("DELETE FROM schedule_rows")
    suspend fun clearAllScheduleRows()

    @Query("SELECT COUNT(*) FROM template_rows")
    fun observeTemplateCount(): Flow<Int>

    @Query("SELECT * FROM template_rows ORDER BY sortOrder ASC, id ASC")
    suspend fun getTemplateRows(): List<TemplateRowEntity>

    @Query("DELETE FROM template_rows")
    suspend fun clearTemplateRows()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplateRows(rows: List<TemplateRowEntity>)

    @Transaction
    suspend fun swapRowOrders(first: ScheduleRowEntity, second: ScheduleRowEntity) {
        updateRows(
            listOf(
                first.copy(sortOrder = second.sortOrder),
                second.copy(sortOrder = first.sortOrder)
            )
        )
    }

    @Transaction
    suspend fun saveTemplate(rows: List<TemplateRowEntity>) {
        clearTemplateRows()
        if (rows.isNotEmpty()) {
            insertTemplateRows(rows)
        }
    }

    @Transaction
    suspend fun replaceAllData(
        scheduleRows: List<ScheduleRowEntity>,
        templateRows: List<TemplateRowEntity>
    ) {
        clearAllScheduleRows()
        if (scheduleRows.isNotEmpty()) {
            insertRows(scheduleRows)
        }
        clearTemplateRows()
        if (templateRows.isNotEmpty()) {
            insertTemplateRows(templateRows)
        }
    }
}
