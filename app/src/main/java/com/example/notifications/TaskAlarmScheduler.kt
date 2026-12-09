package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.DayGridDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.toDomain
import com.example.model.DayDate
import com.example.model.ReminderMath
import com.example.model.ScheduleRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Synchronizes DayGrid's Room schedule rows with Android's OS-level AlarmManager so
 * advance alarms fire even when the app is minimized, swiped away, or the device reboots.
 */
class TaskAlarmScheduler(private val context: Context) {

    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val trackingPrefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    suspend fun resyncAllUpcomingAlarms() = withContext(Dispatchers.IO) {
        val userPrefs = UserPreferencesRepository(appContext)
        val enabled = userPrefs.notificationsEnabled.first()
        val leadMinutes = userPrefs.alertLeadMinutes.first()

        cancelPreviouslyScheduledAlarms()

        if (!enabled) return@withContext

        val dao = DayGridDatabase.getInstance(appContext).scheduleDao()
        val today = DayDate.today()
        val upcoming = dao.getUpcomingScheduledRows(today.key).map { it.toDomain() }
        val nowMillis = System.currentTimeMillis()
        val newScheduledIds = mutableSetOf<String>()

        upcoming.forEach { row ->
            val taskDate = DayDate.parseOrNull(row.dateKey) ?: return@forEach
            val triggerAtMillis = ReminderMath.computeTriggerEpochMillis(
                taskDate = taskDate,
                startTime = row.startTime,
                leadMinutes = leadMinutes
            ) ?: return@forEach

            if (triggerAtMillis > nowMillis) {
                scheduleRowAlarm(row, triggerAtMillis)
                newScheduledIds.add(row.id.toString())
            }
        }

        trackingPrefs.edit().putStringSet(KEY_SCHEDULED_ROW_IDS, newScheduledIds).apply()
    }

    fun cancelAlarmForRow(rowId: Long) {
        val pendingIntent = buildAlarmPendingIntent(rowId, createIfMissing = false)
        if (pendingIntent != null) {
            runCatching { alarmManager.cancel(pendingIntent) }
            pendingIntent.cancel()
        }
        val existing = trackingPrefs.getStringSet(KEY_SCHEDULED_ROW_IDS, emptySet())
            ?.toMutableSet() ?: mutableSetOf()
        if (existing.remove(rowId.toString())) {
            trackingPrefs.edit().putStringSet(KEY_SCHEDULED_ROW_IDS, existing).apply()
        }
    }

    private fun cancelPreviouslyScheduledAlarms() {
        val existing = trackingPrefs.getStringSet(KEY_SCHEDULED_ROW_IDS, emptySet()).orEmpty()
        existing.forEach { rawId ->
            val rowId = rawId.toLongOrNull() ?: return@forEach
            val pendingIntent = buildAlarmPendingIntent(rowId, createIfMissing = false)
            if (pendingIntent != null) {
                runCatching { alarmManager.cancel(pendingIntent) }
                pendingIntent.cancel()
            }
        }
        trackingPrefs.edit().remove(KEY_SCHEDULED_ROW_IDS).apply()
    }

    private fun scheduleRowAlarm(row: ScheduleRow, triggerAtMillis: Long) {
        val pendingIntent = buildAlarmPendingIntent(row.id, createIfMissing = true) ?: return
        runCatching {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }
    }

    private fun buildAlarmPendingIntent(rowId: Long, createIfMissing: Boolean): PendingIntent? {
        val intent = Intent(appContext, TaskAlarmReceiver::class.java).apply {
            action = TaskAlarmReceiver.ACTION_FIRE_ALARM
            putExtra(TaskAlarmReceiver.EXTRA_ROW_ID, rowId)
        }
        val flags = if (createIfMissing) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        }
        return PendingIntent.getBroadcast(
            appContext,
            requestCodeFor(rowId),
            intent,
            flags
        )
    }

    companion object {
        private const val PREFS_NAME = "daygrid_alarm_tracker"
        private const val KEY_SCHEDULED_ROW_IDS = "scheduled_row_ids"

        private fun requestCodeFor(rowId: Long): Int = (rowId and 0x7FFFFFFFL).toInt()
    }
}
