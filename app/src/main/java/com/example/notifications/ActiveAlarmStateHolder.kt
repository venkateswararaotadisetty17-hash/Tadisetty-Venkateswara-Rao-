package com.example.notifications

import com.example.model.TaskReminderAlert
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveAlarmState(
    val alert: TaskReminderAlert? = null,
    val isRinging: Boolean = false
)

/**
 * Process-wide holder keeping AlarmPlaybackService, TaskAlarmReceiver,
 * and DayGrid's in-app Stop Alarm banner synchronized.
 */
object ActiveAlarmStateHolder {
    private val _state = MutableStateFlow(ActiveAlarmState())
    val state: StateFlow<ActiveAlarmState> = _state.asStateFlow()

    fun setActive(alert: TaskReminderAlert, isRinging: Boolean) {
        _state.value = ActiveAlarmState(alert = alert, isRinging = isRinging)
    }

    fun markStoppedButKeepBanner() {
        val current = _state.value
        if (current.alert != null) {
            _state.value = current.copy(isRinging = false)
        }
    }

    fun clear() {
        _state.value = ActiveAlarmState(alert = null, isRinging = false)
    }
}
