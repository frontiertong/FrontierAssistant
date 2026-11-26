package com.frontier.assistant.ui

import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.frontier.assistant.FrontierApp
import com.frontier.assistant.alarm.ReminderNotificationHelper
import com.frontier.assistant.data.calendar.CalendarEventItem
import com.frontier.assistant.data.reminder.DailyReminder
import com.frontier.assistant.data.weather.CityOption
import com.frontier.assistant.data.weather.WeatherSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AssistantUiState(
    val hasCalendarPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val hasLocationPermission: Boolean = false,
    val calendarEvents: List<CalendarEventItem> = emptyList(),
    val isLoadingCalendar: Boolean = false,
    val weather: WeatherSnapshot? = null,
    val isLoadingWeather: Boolean = false,
    val weatherError: String? = null,
    val selectedCity: CityOption = CityOption("北京", 39.9042, 116.4074),
    val autoLocationEnabled: Boolean = false,
)

class AssistantViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as FrontierApp

    private val _uiState = MutableStateFlow(
        AssistantUiState(
            selectedCity = app.weatherRepository.getSelectedCity(),
            autoLocationEnabled = app.weatherRepository.isAutoLocationEnabled(),
        )
    )
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    val reminders: StateFlow<List<DailyReminder>> = app.reminderRepository.reminders
    val presetCities: List<CityOption> = app.weatherRepository.presetCities

    init {
        refreshAll()
    }

    fun refreshPermissions() {
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                app,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        _uiState.update {
            it.copy(
                hasCalendarPermission = app.calendarRepository.hasCalendarPermission(),
                hasNotificationPermission = notifGranted,
                canScheduleExactAlarms = app.reminderScheduler.canScheduleExactAlarms(),
                hasLocationPermission = app.weatherRepository.hasLocationPermission(),
            )
        }
    }

    fun refreshAll() {
        refreshPermissions()
        refreshCalendar()
        refreshWeather()
    }

    fun refreshCalendar() {
        viewModelScope.launch {
            val granted = app.calendarRepository.hasCalendarPermission()
            _uiState.update { it.copy(hasCalendarPermission = granted, isLoadingCalendar = granted) }
            if (!granted) {
                _uiState.update { it.copy(calendarEvents = emptyList(), isLoadingCalendar = false) }
                return@launch
            }
            val events = runCatching { app.calendarRepository.getTodayEvents() }.getOrDefault(emptyList())
            _uiState.update { it.copy(calendarEvents = events, isLoadingCalendar = false) }
        }
    }

    fun refreshWeather() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingWeather = true, weatherError = null) }
            val result = app.weatherRepository.loadWeather()
            result.fold(
                onSuccess = { snapshot ->
                    _uiState.update {
                        it.copy(
                            weather = snapshot,
                            isLoadingWeather = false,
                            weatherError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingWeather = false,
                            weatherError = error.message ?: "暂时无法获取天气，请检查网络",
                        )
                    }
                },
            )
        }
    }

    fun selectCity(city: CityOption) {
        app.weatherRepository.saveSelectedCity(city)
        _uiState.update {
            it.copy(selectedCity = city, autoLocationEnabled = false)
        }
        refreshWeather()
    }

    fun setAutoLocation(enabled: Boolean) {
        app.weatherRepository.setAutoLocationEnabled(enabled)
        _uiState.update { it.copy(autoLocationEnabled = enabled) }
        refreshWeather()
    }

    fun saveReminder(reminder: DailyReminder) {
        val saved = app.reminderRepository.upsert(reminder)
        app.reminderScheduler.schedule(saved)
    }

    fun toggleReminder(id: Long, enabled: Boolean) {
        val updated = app.reminderRepository.toggle(id, enabled) ?: return
        if (updated.enabled) {
            app.reminderScheduler.schedule(updated)
        } else {
            app.reminderScheduler.cancel(updated.id)
        }
    }

    fun deleteReminder(id: Long) {
        app.reminderScheduler.cancel(id)
        app.reminderRepository.delete(id)
    }

    fun sendTestNotification(reminder: DailyReminder) {
        ReminderNotificationHelper.showReminderNotification(app, reminder)
    }
}
