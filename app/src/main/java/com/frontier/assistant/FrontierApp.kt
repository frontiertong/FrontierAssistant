package com.frontier.assistant

import android.app.Application
import com.frontier.assistant.alarm.ReminderNotificationHelper
import com.frontier.assistant.alarm.ReminderScheduler
import com.frontier.assistant.data.calendar.SystemCalendarRepository
import com.frontier.assistant.data.reminder.ReminderRepository
import com.frontier.assistant.data.weather.WeatherRepository

class FrontierApp : Application() {

    lateinit var calendarRepository: SystemCalendarRepository
        private set
    lateinit var weatherRepository: WeatherRepository
        private set
    lateinit var reminderRepository: ReminderRepository
        private set
    lateinit var reminderScheduler: ReminderScheduler
        private set

    override fun onCreate() {
        super.onCreate()
        calendarRepository = SystemCalendarRepository(this)
        weatherRepository = WeatherRepository(this)
        reminderRepository = ReminderRepository(this)
        reminderScheduler = ReminderScheduler(this)

        ReminderNotificationHelper.ensureChannel(this)
        reminderScheduler.rescheduleAll(reminderRepository.getAll())
    }
}
