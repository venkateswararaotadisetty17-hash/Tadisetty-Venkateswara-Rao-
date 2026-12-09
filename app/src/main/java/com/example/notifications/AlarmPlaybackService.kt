package com.example.notifications

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.example.model.AlertSoundMode
import com.example.model.ReminderMath
import com.example.model.TaskReminderAlert
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * Play-compliant mediaPlayback foreground service that rings the loud digital alarm
 * (or plays the gentle chime) reliably even when DayGrid is closed or the screen is off.
 */
class AlarmPlaybackService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var notifier: TaskReminderNotifier
    private var currentNotifId: Int? = null

    override fun onCreate() {
        super.onCreate()
        notifier = TaskReminderNotifier(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopPlaybackAndSelf(clearBanner = true)
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val alert = extractAlert(intent)
                if (alert == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startAlertPlayback(alert)
            }
            else -> {
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startAlertPlayback(alert: TaskReminderAlert) {
        val isLoud = alert.soundMode == AlertSoundMode.LOUD_ALARM
        val notifId = TaskReminderNotifier.notificationIdFor(alert)
        currentNotifId = notifId
        val notification = notifier.buildAlarmNotification(
            alert = alert,
            includeStopAction = isLoud
        )

        val startedForeground = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    notifId,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(notifId, notification)
            }
        }.isSuccess

        if (!startedForeground) {
            notifier.showNativeNotification(alert, includeStopAction = isLoud)
        }

        ActiveAlarmStateHolder.setActive(alert = alert, isRinging = isLoud)

        if (isLoud) {
            notifier.startLoudAlarm(serviceScope) {
                // Auto-stopped after 30s timeout: keep banner dismissible & post standard reminder notification.
                ActiveAlarmStateHolder.markStoppedButKeepBanner()
                stopForegroundCompat(removeNotification = false)
                notifier.showNativeNotification(alert, includeStopAction = false)
                stopSelf()
            }
        } else {
            notifier.playGentleChime(serviceScope) {
                ActiveAlarmStateHolder.markStoppedButKeepBanner()
                stopForegroundCompat(removeNotification = false)
                notifier.showNativeNotification(alert, includeStopAction = false)
                stopSelf()
            }
        }
    }

    private fun stopPlaybackAndSelf(clearBanner: Boolean) {
        notifier.stopAudioAndVibration()
        currentNotifId?.let { notifier.cancelNotification(it) }
        currentNotifId = null
        if (clearBanner) {
            ActiveAlarmStateHolder.clear()
        } else {
            ActiveAlarmStateHolder.markStoppedButKeepBanner()
        }
        stopForegroundCompat(removeNotification = true)
        stopSelf()
    }

    private fun stopForegroundCompat(removeNotification: Boolean) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(
                    if (removeNotification) STOP_FOREGROUND_REMOVE else STOP_FOREGROUND_DETACH
                )
            } else {
                @Suppress("DEPRECATION")
                stopForeground(removeNotification)
            }
        }
    }

    override fun onDestroy() {
        notifier.stopAudioAndVibration()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun extractAlert(intent: Intent): TaskReminderAlert? {
        val alertKey = intent.getStringExtra(EXTRA_ALERT_KEY) ?: return null
        val rowId = intent.getLongExtra(EXTRA_ROW_ID, -1L)
        val taskTitle = intent.getStringExtra(EXTRA_TASK_TITLE).orEmpty()
        val startTime = intent.getStringExtra(EXTRA_START_TIME).orEmpty()
        val reason = intent.getStringExtra(EXTRA_REASON).orEmpty()
        val leadMinutes = intent.getIntExtra(EXTRA_LEAD_MINUTES, ReminderMath.DEFAULT_LEAD_MINUTES)
        val soundMode = AlertSoundMode.fromName(intent.getStringExtra(EXTRA_SOUND_MODE))
        return TaskReminderAlert(
            alertKey = alertKey,
            rowId = rowId,
            taskTitle = taskTitle,
            startTime = startTime,
            reason = reason,
            leadMinutes = leadMinutes,
            soundMode = soundMode
        )
    }

    companion object {
        const val ACTION_START = "com.example.action.START_ALARM_PLAYBACK"
        const val ACTION_STOP = "com.example.action.STOP_ALARM_PLAYBACK"

        private const val EXTRA_ALERT_KEY = "extra_alert_key"
        private const val EXTRA_ROW_ID = "extra_row_id"
        private const val EXTRA_TASK_TITLE = "extra_task_title"
        private const val EXTRA_START_TIME = "extra_start_time"
        private const val EXTRA_REASON = "extra_reason"
        private const val EXTRA_LEAD_MINUTES = "extra_lead_minutes"
        private const val EXTRA_SOUND_MODE = "extra_sound_mode"

        fun start(context: Context, alert: TaskReminderAlert) {
            val intent = Intent(context.applicationContext, AlarmPlaybackService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_ALERT_KEY, alert.alertKey)
                putExtra(EXTRA_ROW_ID, alert.rowId)
                putExtra(EXTRA_TASK_TITLE, alert.taskTitle)
                putExtra(EXTRA_START_TIME, alert.startTime)
                putExtra(EXTRA_REASON, alert.reason)
                putExtra(EXTRA_LEAD_MINUTES, alert.leadMinutes)
                putExtra(EXTRA_SOUND_MODE, alert.soundMode.name)
            }
            runCatching {
                ContextCompat.startForegroundService(context.applicationContext, intent)
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            val activeAlert = ActiveAlarmStateHolder.state.value.alert
            if (activeAlert != null) {
                TaskReminderNotifier(appCtx).cancelNotification(
                    TaskReminderNotifier.notificationIdFor(activeAlert)
                )
            }
            ActiveAlarmStateHolder.clear()
            runCatching {
                appCtx.stopService(Intent(appCtx, AlarmPlaybackService::class.java))
            }
        }
    }
}
