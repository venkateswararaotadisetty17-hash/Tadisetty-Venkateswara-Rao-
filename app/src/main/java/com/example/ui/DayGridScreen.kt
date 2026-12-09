package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.DayDate
import com.example.model.ReminderMath
import com.example.model.ScheduleRow
import com.example.model.TimeField
import com.example.notifications.AlarmPlaybackService
import com.example.notifications.TaskAlarmScheduler
import com.example.notifications.TaskReminderNotifier
import com.example.ui.components.AlertSettingsDialog
import com.example.ui.components.DateSwitcherBar
import com.example.ui.components.DualCompletionAnalyticsHeader
import com.example.ui.components.InAppReminderBanner
import com.example.ui.components.ScheduleSpreadsheetGrid
import com.example.ui.components.ScheduleTopCommandBar
import kotlinx.coroutines.flow.collectLatest
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.Calendar

private data class TimePickerTarget(
    val row: ScheduleRow,
    val field: TimeField
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayGridScreen(
    viewModel: ScheduleViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val notifier = remember(context) { TaskReminderNotifier(context.applicationContext) }
    val alarmScheduler = remember(context) { TaskAlarmScheduler(context.applicationContext) }
    val snackbarHostState = remember { SnackbarHostState() }

    var canScheduleExactAlarms by remember {
        mutableStateOf(alarmScheduler.canScheduleExactAlarms())
    }

    LifecycleResumeEffect(alarmScheduler) {
        val updated = alarmScheduler.canScheduleExactAlarms()
        if (updated != canScheduleExactAlarms) {
            canScheduleExactAlarms = updated
            if (updated) {
                viewModel.resyncAlarms()
            }
        }
        onPauseOrDispose {}
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showAlertSettings by remember { mutableStateOf(false) }
    var timePickerTarget by remember { mutableStateOf<TimePickerTarget?>(null) }

    val undoLabel = stringResource(R.string.action_undo)
    val rowDeletedMsg = stringResource(R.string.msg_row_deleted)
    val yesterdayEmptyMsg = stringResource(R.string.msg_yesterday_empty)
    val templateEmptySaveMsg = stringResource(R.string.msg_template_empty_save)
    val noTemplateMsg = stringResource(R.string.msg_no_template)
    val dayClearedMsg = stringResource(R.string.msg_day_cleared)
    val notifDisabledMsg = stringResource(R.string.msg_notif_disabled)
    val testAlarmTitle = stringResource(R.string.test_alarm_sample_title)
    val testAlarmReason = stringResource(R.string.test_alarm_sample_reason)

    // Runtime notification permission launcher for Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val lead = uiState.alertLeadMinutes
        viewModel.setNotificationsEnabled(
            enabled = true,
            feedbackMessage = if (granted) {
                context.getString(R.string.msg_notif_enabled, lead)
            } else {
                context.getString(R.string.msg_notif_enabled_in_app, lead)
            }
        )
    }

    // Zero-permission Storage Access Framework launchers
    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsvToStream(
                writeContent = { csv ->
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        OutputStreamWriter(stream, Charsets.UTF_8).use { writer ->
                            writer.write(csv)
                        }
                    } ?: error("Unable to open output stream")
                },
                onSuccessMessage = { dateKey -> context.getString(R.string.msg_csv_exported, dateKey) },
                onFailureMessage = { err -> context.getString(R.string.msg_backup_failed, err) }
            )
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportJsonToStream(
                writeContent = { json ->
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        OutputStreamWriter(stream, Charsets.UTF_8).use { writer ->
                            writer.write(json)
                        }
                    } ?: error("Unable to open output stream")
                },
                onSuccessMessage = { count -> context.getString(R.string.msg_json_exported, count) },
                onFailureMessage = { err -> context.getString(R.string.msg_backup_failed, err) }
            )
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importJsonFromStream(
                readContent = {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                    } ?: error("Unable to read selected file")
                },
                onSuccessMessage = { tasks, days ->
                    context.getString(R.string.msg_json_imported, tasks, days)
                },
                onFailureMessage = { err -> context.getString(R.string.msg_backup_failed, err) }
            )
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is ScheduleUiEvent.ShowMessage -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = if (event.canUndoDelete) undoLabel else null,
                        duration = if (event.canUndoDelete) SnackbarDuration.Long else SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed && event.canUndoDelete) {
                        viewModel.undoLastDelete()
                    }
                }
                is ScheduleUiEvent.FireTaskReminder -> {
                    AlarmPlaybackService.start(context, event.alert)
                }
                ScheduleUiEvent.StopAlarmSound -> {
                    AlarmPlaybackService.stop(context)
                }
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .onPreviewKeyEvent { keyEvent ->
                // Hardware keyboard shortcut: Alt + N to quick-add a new row
                if (keyEvent.type == KeyEventType.KeyDown &&
                    keyEvent.isAltPressed &&
                    keyEvent.key == Key.N
                ) {
                    viewModel.addRow()
                    true
                } else {
                    false
                }
            },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ScheduleTopCommandBar(
                isDarkMode = uiState.isDarkMode,
                notificationsEnabled = uiState.notificationsEnabled,
                alertLeadMinutes = uiState.alertLeadMinutes,
                hasDefaultTemplate = uiState.hasDefaultTemplate,
                hasTasks = uiState.rows.isNotEmpty(),
                onQuickAddRow = { viewModel.addRow() },
                onOpenAlertSettings = { showAlertSettings = true },
                onToggleTheme = { viewModel.toggleDarkMode() },
                onCopyYesterday = {
                    viewModel.copyYesterdaySchedule(
                        onCopiedMessage = { count -> context.getString(R.string.msg_copied_yesterday, count) },
                        emptyYesterdayMessage = yesterdayEmptyMsg
                    )
                },
                onSaveTemplate = {
                    viewModel.saveAsDefaultTemplate(
                        onSavedMessage = { count -> context.getString(R.string.msg_template_saved, count) },
                        emptySaveMessage = templateEmptySaveMsg
                    )
                },
                onApplyTemplate = {
                    viewModel.applyDefaultTemplate(
                        onAppliedMessage = { count -> context.getString(R.string.msg_template_applied, count) },
                        noTemplateMessage = noTemplateMsg
                    )
                },
                onTestAlarm = {
                    viewModel.triggerTestAlarm(
                        sampleTitle = testAlarmTitle,
                        sampleReason = testAlarmReason
                    )
                },
                onClearDay = { viewModel.clearCurrentDay(dayClearedMsg) },
                onExportCsv = {
                    exportCsvLauncher.launch("daygrid-${uiState.selectedDate.key}.csv")
                },
                onExportJson = {
                    exportJsonLauncher.launch("daygrid-backup-${uiState.selectedDate.key}.json")
                },
                onImportJson = {
                    importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
            )

            InAppReminderBanner(
                alert = uiState.activeReminderAlert,
                isAlarmRinging = uiState.isAlarmRinging,
                onStopAlarm = { viewModel.stopAlarmAndDismissBanner() }
            )

            DateSwitcherBar(
                selectedDate = uiState.selectedDate,
                today = uiState.today,
                onPreviousDay = { viewModel.goToPreviousDay() },
                onNextDay = { viewModel.goToNextDay() },
                onSelectDate = { viewModel.selectDate(it) },
                onOpenDatePicker = { showDatePicker = true }
            )

            DualCompletionAnalyticsHeader(
                selectedDate = uiState.selectedDate,
                completedCount = uiState.completedCount,
                totalCount = uiState.totalCount,
                completionPercent = uiState.completionPercent,
                completionFraction = uiState.completionFraction,
                dailyTier = uiState.completionTier,
                monthlyStats = uiState.monthlyStats,
                monthlyTier = uiState.monthlyTier
            )

            ScheduleSpreadsheetGrid(
                rows = uiState.rows,
                focusedCell = uiState.focusedCell,
                hasDefaultTemplate = uiState.hasDefaultTemplate,
                onToggleDone = { viewModel.toggleRowDone(it) },
                onPickTime = { row, field -> timePickerTarget = TimePickerTarget(row, field) },
                onTaskChange = { row, text -> viewModel.updateRowTask(row, text) },
                onCategoryChange = { row, category -> viewModel.updateRowCategory(row, category) },
                onReasonChange = { row, reason -> viewModel.updateRowReason(row, reason) },
                onMoveUp = { viewModel.moveRowUp(it) },
                onMoveDown = { viewModel.moveRowDown(it) },
                onDeleteRow = { viewModel.deleteRow(it, rowDeletedMsg) },
                onAddRow = { viewModel.addRow() },
                onCellFocused = { viewModel.setFocusedCell(it) },
                onTabNext = { rowId, col -> viewModel.advanceCellHorizontally(rowId, col) },
                onEnterDown = { rowId, col -> viewModel.commitAndMoveDown(rowId, col) },
                onCopyYesterday = {
                    viewModel.copyYesterdaySchedule(
                        onCopiedMessage = { count -> context.getString(R.string.msg_copied_yesterday, count) },
                        emptyYesterdayMessage = yesterdayEmptyMsg
                    )
                },
                onApplyTemplate = {
                    viewModel.applyDefaultTemplate(
                        onAppliedMessage = { count -> context.getString(R.string.msg_template_applied, count) },
                        noTemplateMessage = noTemplateMsg
                    )
                },
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (showAlertSettings) {
        AlertSettingsDialog(
            notificationsEnabled = uiState.notificationsEnabled,
            leadMinutes = uiState.alertLeadMinutes,
            soundMode = uiState.alertSoundMode,
            isAlarmRinging = uiState.isAlarmRinging,
            canScheduleExactAlarms = canScheduleExactAlarms,
            onToggleEnabled = { enable ->
                if (!enable) {
                    viewModel.setNotificationsEnabled(false, notifDisabledMsg)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !notifier.hasSystemNotificationPermission()
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.setNotificationsEnabled(
                        enabled = true,
                        feedbackMessage = context.getString(
                            R.string.msg_notif_enabled,
                            uiState.alertLeadMinutes
                        )
                    )
                }
            },
            onSelectLeadMinutes = { viewModel.setAlertLeadMinutes(it) },
            onSelectSoundMode = { viewModel.setAlertSoundMode(it) },
            onOpenExactAlarmSettings = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val exactIntent = Intent(
                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    val launched = runCatching { context.startActivity(exactIntent) }.isSuccess
                    if (!launched) {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:${context.packageName}")
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                }
            },
            onTestAlert = {
                viewModel.triggerTestAlarm(
                    sampleTitle = testAlarmTitle,
                    sampleReason = testAlarmReason
                )
            },
            onStopAlarm = { viewModel.stopAlarmAndDismissBanner() },
            onDismiss = { showAlertSettings = false }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = uiState.selectedDate.toUtcEpochMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            viewModel.selectDate(DayDate.fromUtcEpochMillis(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.dialog_pick_date_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.dialog_pick_date_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    timePickerTarget?.let { target ->
        val existingRaw = when (target.field) {
            TimeField.START -> target.row.startTime
            TimeField.END -> target.row.endTime
        }
        val parsed = ReminderMath.parseHourMinute(existingRaw)
        val fallbackCal = remember(target) { Calendar.getInstance() }
        val initialHour = parsed?.first ?: fallbackCal.get(Calendar.HOUR_OF_DAY)
        val initialMinute = parsed?.second ?: fallbackCal.get(Calendar.MINUTE)

        ScheduleTimePickerDialog(
            title = stringResource(
                if (target.field == TimeField.START) {
                    R.string.dialog_start_time_title
                } else {
                    R.string.dialog_end_time_title
                }
            ),
            initialHour = initialHour,
            initialMinute = initialMinute,
            canClear = existingRaw.isNotBlank(),
            onDismiss = { timePickerTarget = null },
            onClear = {
                when (target.field) {
                    TimeField.START -> viewModel.updateRowStartTime(target.row, "")
                    TimeField.END -> viewModel.updateRowEndTime(target.row, "")
                }
                timePickerTarget = null
            },
            onConfirm = { hour, minute ->
                val formatted = ReminderMath.formatTime(hour, minute)
                when (target.field) {
                    TimeField.START -> viewModel.updateRowStartTime(target.row, formatted)
                    TimeField.END -> viewModel.updateRowEndTime(target.row, formatted)
                }
                timePickerTarget = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleTimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    canClear: Boolean,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                TimePicker(state = timePickerState)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (canClear) {
                        TextButton(onClick = onClear) {
                            Text(
                                text = stringResource(R.string.dialog_time_clear),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.height(1.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(R.string.dialog_pick_date_cancel))
                        }
                        TextButton(
                            onClick = { onConfirm(timePickerState.hour, timePickerState.minute) }
                        ) {
                            Text(stringResource(R.string.dialog_time_confirm))
                        }
                    }
                }
            }
        }
    }
}
