package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ScheduleRepository
import com.example.data.local.DayGridDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.notifications.TaskAlarmScheduler
import com.example.ui.DayGridScreen
import com.example.ui.ScheduleViewModel
import com.example.ui.theme.DayGridTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = DayGridDatabase.getInstance(applicationContext)
        val prefs = UserPreferencesRepository(applicationContext)
        val repository = ScheduleRepository(
            dao = database.scheduleDao(),
            prefs = prefs
        )
        val alarmScheduler = TaskAlarmScheduler(applicationContext)
        val viewModelFactory = ScheduleViewModel.Factory(repository, alarmScheduler)

        setContent {
            val scheduleViewModel: ScheduleViewModel = viewModel(factory = viewModelFactory)
            val uiState by scheduleViewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.isDarkMode) {
                if (uiState.isDarkMode) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT
                        )
                    )
                }
            }

            DayGridTheme(darkTheme = uiState.isDarkMode) {
                DayGridScreen(viewModel = scheduleViewModel)
            }
        }
    }
}
