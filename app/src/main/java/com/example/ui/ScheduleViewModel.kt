package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ScheduleRepository
import com.example.model.AlertSoundMode
import com.example.model.DayDate
import com.example.model.EditableColumn
import com.example.model.FocusedCell
import com.example.model.MonthlyStats
import com.example.model.ReminderMath
import com.example.model.ScheduleRow
import com.example.model.TaskReminderAlert
import com.example.notifications.ActiveAlarmStateHolder
import com.example.notifications.TaskAlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.roundToInt

enum class CompletionTier {
    EMPTY,
    LOW,      // < 40%
    MEDIUM,   // 40% - 79%
    HIGH      // >= 80%
}

data class ScheduleUiState(
    val selectedDate: DayDate = DayDate.today(),
    val today: DayDate = DayDate.today(),
    val rows: List<ScheduleRow> = emptyList(),
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val completionPercent: Int = 0,
    val completionFraction: Float = 0f,
    val completionTier: CompletionTier = CompletionTier.EMPTY,
    val monthlyStats: MonthlyStats = MonthlyStats(),
    val monthlyTier: CompletionTier = CompletionTier.EMPTY,
    val isDarkMode: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val alertLeadMinutes: Int = ReminderMath.DEFAULT_LEAD_MINUTES,
    val alertSoundMode: AlertSoundMode = AlertSoundMode.LOUD_ALARM,
    val hasDefaultTemplate: Boolean = false,
    val focusedCell: FocusedCell? = null,
    val activeReminderAlert: TaskReminderAlert? = null,
    val isAlarmRinging: Boolean = false,
    val isLoaded: Boolean = false
)

sealed interface ScheduleUiEvent {
    data class ShowMessage(val message: String, val canUndoDelete: Boolean = false) : ScheduleUiEvent
    data class FireTaskReminder(val alert: TaskReminderAlert) : ScheduleUiEvent
    data object StopAlarmSound : ScheduleUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleViewModel(
    private val repository: ScheduleRepository,
    private val alarmScheduler: TaskAlarmScheduler
) : ViewModel() {

    private val todayDate = DayDate.today()
    private val _selectedDate = MutableStateFlow(todayDate)
    private val _focusedCell = MutableStateFlow<FocusedCell?>(null)
    private val _events = MutableSharedFlow<ScheduleUiEvent>(extraBufferCapacity = 12)
    val events: SharedFlow<ScheduleUiEvent> = _events.asSharedFlow()

    private var lastDeletedRow: ScheduleRow? = null

    private val rowsForSelectedDate = _selectedDate.flatMapLatest { date ->
        repository.observeRowsForDate(date.key)
    }

    private val monthlyStatsForSelectedMonth = _selectedDate.flatMapLatest { date ->
        repository.observeMonthlyStats(date.monthPrefix)
    }

    private data class AlertConfig(
        val enabled: Boolean,
        val leadMinutes: Int,
        val soundMode: AlertSoundMode
    )

    private val alertConfigFlow = combine(
        repository.notificationsEnabled,
        repository.alertLeadMinutes,
        repository.alertSoundMode
    ) { enabled, leadMinutes, soundMode ->
        AlertConfig(enabled, leadMinutes, soundMode)
    }

    private data class CoreSlice(
        val date: DayDate,
        val rows: List<ScheduleRow>,
        val monthlyStats: MonthlyStats,
        val isDark: Boolean,
        val alertConfig: AlertConfig
    )

    private val coreSlice = combine(
        _selectedDate,
        rowsForSelectedDate,
        monthlyStatsForSelectedMonth,
        repository.isDarkMode,
        alertConfigFlow
    ) { date, rows, monthly, isDark, alertConfig ->
        CoreSlice(date, rows, monthly, isDark, alertConfig)
    }

    val uiState: StateFlow<ScheduleUiState> = combine(
        coreSlice,
        repository.hasDefaultTemplate,
        _focusedCell,
        ActiveAlarmStateHolder.state
    ) { core, hasTemplate, focusedCell, alarmState ->
        val total = core.rows.size
        val completed = core.rows.count { it.isDone }
        val fraction = if (total == 0) 0f else completed.toFloat() / total.toFloat()
        val percent = if (total == 0) 0 else (fraction * 100f).roundToInt()

        ScheduleUiState(
            selectedDate = core.date,
            today = todayDate,
            rows = core.rows,
            completedCount = completed,
            totalCount = total,
            completionPercent = percent,
            completionFraction = fraction,
            completionTier = computeTier(total, percent),
            monthlyStats = core.monthlyStats,
            monthlyTier = computeTier(core.monthlyStats.totalTasks, core.monthlyStats.completionPercent),
            isDarkMode = core.isDark,
            notificationsEnabled = core.alertConfig.enabled,
            alertLeadMinutes = core.alertConfig.leadMinutes,
            alertSoundMode = core.alertConfig.soundMode,
            hasDefaultTemplate = hasTemplate,
            focusedCell = focusedCell,
            activeReminderAlert = alarmState.alert,
            isAlarmRinging = alarmState.isRinging,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ScheduleUiState(selectedDate = todayDate, today = todayDate)
    )

    init {
        viewModelScope.launch {
            repository.seedInitialSampleIfNeeded(todayDate)
            alarmScheduler.resyncAllUpcomingAlarms()
        }
    }

    private fun computeTier(total: Int, percent: Int): CompletionTier = when {
        total == 0 -> CompletionTier.EMPTY
        percent < 40 -> CompletionTier.LOW
        percent < 80 -> CompletionTier.MEDIUM
        else -> CompletionTier.HIGH
    }

    fun resyncAlarms() {
        viewModelScope.launch {
            alarmScheduler.resyncAllUpcomingAlarms()
        }
    }

    fun triggerTestAlarm(sampleTitle: String, sampleReason: String) {
        val current = uiState.value
        val cal = Calendar.getInstance()
        cal.add(Calendar.MINUTE, current.alertLeadMinutes)
        val startPreview = ReminderMath.formatTime(
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
        val alert = TaskReminderAlert(
            alertKey = "test_alarm_${System.currentTimeMillis()}",
            rowId = -1L,
            taskTitle = sampleTitle,
            startTime = startPreview,
            reason = sampleReason,
            leadMinutes = current.alertLeadMinutes,
            soundMode = current.alertSoundMode
        )
        viewModelScope.launch {
            _events.emit(ScheduleUiEvent.FireTaskReminder(alert))
        }
    }

    fun setAlertLeadMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.setAlertLeadMinutes(minutes)
            alarmScheduler.resyncAllUpcomingAlarms()
        }
    }

    fun setAlertSoundMode(mode: AlertSoundMode) {
        viewModelScope.launch {
            repository.setAlertSoundMode(mode)
            if (mode == AlertSoundMode.GENTLE_CHIME && ActiveAlarmStateHolder.state.value.isRinging) {
                _events.emit(ScheduleUiEvent.StopAlarmSound)
            }
            alarmScheduler.resyncAllUpcomingAlarms()
        }
    }

    fun stopAlarmAndDismissBanner() {
        viewModelScope.launch {
            _events.emit(ScheduleUiEvent.StopAlarmSound)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean, feedbackMessage: String) {
        viewModelScope.launch {
            repository.setNotificationsEnabled(enabled)
            alarmScheduler.resyncAllUpcomingAlarms()
            if (!enabled && ActiveAlarmStateHolder.state.value.alert != null) {
                _events.emit(ScheduleUiEvent.StopAlarmSound)
            }
            _events.emit(ScheduleUiEvent.ShowMessage(feedbackMessage))
        }
    }

    fun selectDate(date: DayDate) {
        _focusedCell.value = null
        _selectedDate.value = date
    }

    fun goToPreviousDay() = selectDate(_selectedDate.value.minusDays(1))

    fun goToNextDay() = selectDate(_selectedDate.value.plusDays(1))

    fun toggleDarkMode() {
        val next = !uiState.value.isDarkMode
        viewModelScope.launch {
            repository.setDarkMode(next)
        }
    }

    fun setFocusedCell(cell: FocusedCell?) {
        _focusedCell.value = cell
    }

    fun toggleRowDone(row: ScheduleRow) {
        val newDone = !row.isDone
        viewModelScope.launch {
            repository.updateRow(row.copy(isDone = newDone))
            if (newDone) {
                alarmScheduler.cancelAlarmForRow(row.id)
                if (ActiveAlarmStateHolder.state.value.alert?.rowId == row.id) {
                    _events.emit(ScheduleUiEvent.StopAlarmSound)
                }
            } else {
                alarmScheduler.resyncAllUpcomingAlarms()
            }
        }
    }

    fun updateRowStartTime(row: ScheduleRow, newStartTime: String) {
        if (row.startTime == newStartTime) return
        viewModelScope.launch {
            repository.updateRow(row.copy(startTime = newStartTime))
            alarmScheduler.resyncAllUpcomingAlarms()
        }
    }

    fun updateRowEndTime(row: ScheduleRow, newEndTime: String) {
        if (row.endTime == newEndTime) return
        viewModelScope.launch {
            repository.updateRow(row.copy(endTime = newEndTime))
        }
    }

    fun updateRowTask(row: ScheduleRow, newValue: String) {
        if (row.task == newValue) return
        viewModelScope.launch {
            repository.updateRow(row.copy(task = newValue))
        }
    }

    fun updateRowReason(row: ScheduleRow, newValue: String) {
        if (row.reason == newValue) return
        viewModelScope.launch {
            repository.updateRow(row.copy(reason = newValue))
        }
    }

    fun updateRowCategory(row: ScheduleRow, category: String) {
        if (row.category == category) return
        viewModelScope.launch {
            repository.updateRow(row.copy(category = category))
        }
    }

    fun addRow(focusColumn: EditableColumn = EditableColumn.TASK) {
        val dateKey = _selectedDate.value.key
        viewModelScope.launch {
            val newId = repository.addRow(dateKey = dateKey)
            _focusedCell.value = FocusedCell(rowId = newId, column = focusColumn)
        }
    }

    /**
     * Spreadsheet keyboard ergonomics:
     * Tab / IME Next moves across inline editable cells (Task -> Reason -> next row Task).
     */
    fun advanceCellHorizontally(rowId: Long, currentColumn: EditableColumn) {
        val rows = uiState.value.rows
        val rowIndex = rows.indexOfFirst { it.id == rowId }
        if (rowIndex < 0) return

        when (currentColumn) {
            EditableColumn.TASK -> _focusedCell.value = FocusedCell(rowId, EditableColumn.REASON)
            EditableColumn.REASON -> {
                if (rowIndex < rows.lastIndex) {
                    _focusedCell.value = FocusedCell(rows[rowIndex + 1].id, EditableColumn.TASK)
                } else {
                    addRow(focusColumn = EditableColumn.TASK)
                }
            }
        }
    }

    /**
     * Spreadsheet keyboard ergonomics:
     * Enter / IME Done commits the cell and moves down to the same column in the next row.
     */
    fun commitAndMoveDown(rowId: Long, currentColumn: EditableColumn) {
        val rows = uiState.value.rows
        val rowIndex = rows.indexOfFirst { it.id == rowId }
        if (rowIndex < 0) return

        if (rowIndex < rows.lastIndex) {
            _focusedCell.value = FocusedCell(rows[rowIndex + 1].id, currentColumn)
        } else {
            addRow(focusColumn = currentColumn)
        }
    }

    fun moveRowUp(rowId: Long) {
        val dateKey = _selectedDate.value.key
        viewModelScope.launch {
            repository.moveRowUp(dateKey, rowId)
        }
    }

    fun moveRowDown(rowId: Long) {
        val dateKey = _selectedDate.value.key
        viewModelScope.launch {
            repository.moveRowDown(dateKey, rowId)
        }
    }

    fun deleteRow(row: ScheduleRow, deletedMessage: String) {
        lastDeletedRow = row
        if (_focusedCell.value?.rowId == row.id) {
            _focusedCell.value = null
        }
        viewModelScope.launch {
            repository.deleteRow(row.id)
            alarmScheduler.cancelAlarmForRow(row.id)
            if (ActiveAlarmStateHolder.state.value.alert?.rowId == row.id) {
                _events.emit(ScheduleUiEvent.StopAlarmSound)
            }
            _events.emit(ScheduleUiEvent.ShowMessage(deletedMessage, canUndoDelete = true))
        }
    }

    fun undoLastDelete() {
        val rowToRestore = lastDeletedRow ?: return
        lastDeletedRow = null
        viewModelScope.launch {
            repository.restoreRow(rowToRestore)
            alarmScheduler.resyncAllUpcomingAlarms()
        }
    }

    fun clearCurrentDay(clearedMessage: String) {
        val dateKey = _selectedDate.value.key
        _focusedCell.value = null
        viewModelScope.launch {
            repository.clearDay(dateKey)
            alarmScheduler.resyncAllUpcomingAlarms()
            _events.emit(ScheduleUiEvent.ShowMessage(clearedMessage))
        }
    }

    fun copyYesterdaySchedule(
        onCopiedMessage: (Int) -> String,
        emptyYesterdayMessage: String
    ) {
        val target = _selectedDate.value
        viewModelScope.launch {
            val copiedCount = repository.copyYesterdayInto(target)
            if (copiedCount > 0) {
                alarmScheduler.resyncAllUpcomingAlarms()
                _events.emit(ScheduleUiEvent.ShowMessage(onCopiedMessage(copiedCount)))
            } else {
                _events.emit(ScheduleUiEvent.ShowMessage(emptyYesterdayMessage))
            }
        }
    }

    fun saveAsDefaultTemplate(
        onSavedMessage: (Int) -> String,
        emptySaveMessage: String
    ) {
        val dateKey = _selectedDate.value.key
        viewModelScope.launch {
            val savedCount = repository.saveDateAsDefaultTemplate(dateKey)
            if (savedCount > 0) {
                _events.emit(ScheduleUiEvent.ShowMessage(onSavedMessage(savedCount)))
            } else {
                _events.emit(ScheduleUiEvent.ShowMessage(emptySaveMessage))
            }
        }
    }

    fun applyDefaultTemplate(
        onAppliedMessage: (Int) -> String,
        noTemplateMessage: String
    ) {
        val dateKey = _selectedDate.value.key
        viewModelScope.launch {
            val appliedCount = repository.applyDefaultTemplateTo(dateKey)
            if (appliedCount > 0) {
                alarmScheduler.resyncAllUpcomingAlarms()
                _events.emit(ScheduleUiEvent.ShowMessage(onAppliedMessage(appliedCount)))
            } else {
                _events.emit(ScheduleUiEvent.ShowMessage(noTemplateMessage))
            }
        }
    }

    fun exportCsvToStream(
        writeContent: suspend (String) -> Unit,
        onSuccessMessage: (String) -> String,
        onFailureMessage: (String) -> String
    ) {
        val dateKey = _selectedDate.value.key
        viewModelScope.launch {
            runCatching {
                val csv = withContext(Dispatchers.IO) { repository.exportDayCsv(dateKey) }
                withContext(Dispatchers.IO) { writeContent(csv) }
            }.onSuccess {
                _events.emit(ScheduleUiEvent.ShowMessage(onSuccessMessage(dateKey)))
            }.onFailure { err ->
                _events.emit(
                    ScheduleUiEvent.ShowMessage(
                        onFailureMessage(err.localizedMessage ?: "Export error")
                    )
                )
            }
        }
    }

    fun exportJsonToStream(
        writeContent: suspend (String) -> Unit,
        onSuccessMessage: (Int) -> String,
        onFailureMessage: (String) -> String
    ) {
        viewModelScope.launch {
            runCatching {
                val (json, count) = withContext(Dispatchers.IO) { repository.exportAllJson() }
                withContext(Dispatchers.IO) { writeContent(json) }
                count
            }.onSuccess { count ->
                _events.emit(ScheduleUiEvent.ShowMessage(onSuccessMessage(count)))
            }.onFailure { err ->
                _events.emit(
                    ScheduleUiEvent.ShowMessage(
                        onFailureMessage(err.localizedMessage ?: "Export error")
                    )
                )
            }
        }
    }

    fun importJsonFromStream(
        readContent: suspend () -> String,
        onSuccessMessage: (Int, Int) -> String,
        onFailureMessage: (String) -> String
    ) {
        viewModelScope.launch {
            runCatching {
                val raw = withContext(Dispatchers.IO) { readContent() }
                withContext(Dispatchers.IO) { repository.importBackupJson(raw).getOrThrow() }
            }.onSuccess { summary ->
                alarmScheduler.resyncAllUpcomingAlarms()
                _events.emit(
                    ScheduleUiEvent.ShowMessage(
                        onSuccessMessage(summary.totalTasks, summary.totalDays)
                    )
                )
            }.onFailure { err ->
                _events.emit(
                    ScheduleUiEvent.ShowMessage(
                        onFailureMessage(err.localizedMessage ?: "Invalid JSON backup")
                    )
                )
            }
        }
    }

    class Factory(
        private val repository: ScheduleRepository,
        private val alarmScheduler: TaskAlarmScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ScheduleViewModel(repository, alarmScheduler) as T
        }
    }
}
