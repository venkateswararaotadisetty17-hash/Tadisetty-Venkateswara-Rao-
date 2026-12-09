package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.DayGridDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.toDomain
import com.example.model.ReminderMath
import com.example.model.TaskReminderAlert
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * OS-level BroadcastReceiver woken by AlarmManager even when DayGrid is closed,
 * plus handles direct "Stop Alarm" and "Mark Done" notification buttons.
 */
class TaskAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appContext = context.applicationContext

        when (action) {
            ACTION_STOP_ALARM -> {
                val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
                AlarmPlaybackService.stop(appContext)
                if (notifId != 0) {
                    TaskReminderNotifier(appContext).cancelNotification(notifId)
                }
            }
            ACTION_MARK_DONE -> {
                val rowId = intent.getLongExtra(EXTRA_ROW_ID, -1L)
                val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
                AlarmPlaybackService.stop(appContext)
                if (notifId != 0) {
                    TaskReminderNotifier(appContext).cancelNotification(notifId)
                }
                if (rowId > 0L) {
                    val pendingResult = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            DayGridDatabase.getInstance(appContext).scheduleDao().markRowDone(rowId)
                            TaskAlarmScheduler(appContext).cancelAlarmForRow(rowId)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
            ACTION_FIRE_ALARM -> {
                val rowId = intent.getLongExtra(EXTRA_ROW_ID, -1L)
                if (rowId <= 0L) return
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val prefs = UserPreferencesRepository(appContext)
                        val enabled = prefs.notificationsEnabled.first()
                        if (!enabled) return@launch

                        val entity = DayGridDatabase.getInstance(appContext)
                            .scheduleDao()
                            .getRowById(rowId) ?: return@launch
                        val row = entity.toDomain()
                        if (row.isDone || row.startTime.isBlank()) return@launch

                        val leadMinutes = prefs.alertLeadMinutes.first()
                        val soundMode = prefs.alertSoundMode.first()
                        val alert = TaskReminderAlert(
                            alertKey = ReminderMath.buildAlertKey(row),
                            rowId = row.id,
                            taskTitle = row.task,
                            startTime = row.startTime,
                            reason = row.reason,
                            leadMinutes = leadMinutes,
                            soundMode = soundMode
                        )
                        AlarmPlaybackService.start(appContext, alert)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_FIRE_ALARM = "com.example.action.FIRE_TASK_ALARM"
        const val ACTION_STOP_ALARM = "com.example.action.STOP_TASK_ALARM"
        const val ACTION_MARK_DONE = "com.example.action.MARK_TASK_DONE"
        const val EXTRA_ROW_ID = "extra_row_id"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
    }
}
