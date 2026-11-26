package com.frontier.assistant.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.frontier.assistant.FrontierApp
import com.frontier.assistant.MainActivity
import com.frontier.assistant.data.reminder.DailyReminder
import java.time.ZoneId
import java.time.ZonedDateTime

object ReminderNotificationHelper {

    const val CHANNEL_ID = "frontier_daily_reminders"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "每日定点推送",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "独立于系统日历的每日定点事件提醒"
            enableVibration(true)
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun showReminderNotification(context: Context, reminder: DailyReminder) {
        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            reminder.id.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val bodyText = reminder.message.ifBlank { "定点提醒 · ${reminder.formattedTime()}" }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(reminder.title)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(reminder.id.toInt(), notification)
    }
}

class ReminderScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun schedule(reminder: DailyReminder) {
        if (!reminder.enabled) {
            cancel(reminder.id)
            return
        }
        val triggerAtMillis = computeNextTriggerMillis(reminder) ?: return
        val pendingIntent = buildPendingIntent(reminder.id)

        if (canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
        }
    }

    fun cancel(reminderId: Long) {
        alarmManager.cancel(buildPendingIntent(reminderId))
    }

    fun rescheduleAll(reminders: List<DailyReminder>) {
        reminders.forEach { item ->
            if (item.enabled) schedule(item) else cancel(item.id)
        }
    }

    private fun buildPendingIntent(reminderId: Long): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_REMINDER
            putExtra(EXTRA_REMINDER_ID, reminderId)
        }
        return PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val ACTION_TRIGGER_REMINDER = "com.frontier.assistant.ACTION_TRIGGER_REMINDER"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"

        fun computeNextTriggerMillis(
            reminder: DailyReminder,
            now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault()),
        ): Long? {
            var candidate = now
                .withHour(reminder.hour)
                .withMinute(reminder.minute)
                .withSecond(0)
                .withNano(0)

            if (!candidate.isAfter(now)) {
                candidate = candidate.plusDays(1)
            }

            if (reminder.repeatDays.isEmpty()) {
                return candidate.toInstant().toEpochMilli()
            }

            for (offset in 0..7) {
                val target = candidate.plusDays(offset.toLong())
                if (target.dayOfWeek.value in reminder.repeatDays) {
                    return target.toInstant().toEpochMilli()
                }
            }
            return null
        }
    }
}

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val reminderId = intent?.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L) ?: -1L
        if (reminderId <= 0L) return

        val app = context.applicationContext as? FrontierApp ?: return
        val reminder = app.reminderRepository.findById(reminderId) ?: return
        if (!reminder.enabled) return

        ReminderNotificationHelper.showReminderNotification(context, reminder)

        if (reminder.repeatDays.isEmpty()) {
            app.reminderRepository.toggle(reminder.id, false)
        } else {
            app.reminderScheduler.schedule(reminder)
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as? FrontierApp ?: return
        app.reminderScheduler.rescheduleAll(app.reminderRepository.getAll())
    }
}
