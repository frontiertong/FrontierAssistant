package com.frontier.assistant.data.reminder

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.util.Locale

data class DailyReminder(
    val id: Long,
    val title: String,
    val message: String,
    val hour: Int,
    val minute: Int,
    /**
     * 1 = Monday .. 7 = Sunday (对应 java.time.DayOfWeek.value)
     */
    val repeatDays: Set<Int> = ALL_DAYS,
    val enabled: Boolean = true,
) {
    fun formattedTime(): String = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)

    fun repeatSummary(): String {
        val sorted = repeatDays.sorted()
        return when {
            sorted.isEmpty() -> "仅一次"
            sorted.size == 7 -> "每天"
            sorted == listOf(1, 2, 3, 4, 5) -> "工作日"
            sorted == listOf(6, 7) -> "周末"
            else -> sorted.joinToString("、") { dayShortLabel(it) }
        }
    }

    companion object {
        val ALL_DAYS: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7)
        val WORK_DAYS: Set<Int> = setOf(1, 2, 3, 4, 5)
        val WEEKEND_DAYS: Set<Int> = setOf(6, 7)

        fun dayShortLabel(dayValue: Int): String = when (dayValue) {
            DayOfWeek.MONDAY.value -> "周一"
            DayOfWeek.TUESDAY.value -> "周二"
            DayOfWeek.WEDNESDAY.value -> "周三"
            DayOfWeek.THURSDAY.value -> "周四"
            DayOfWeek.FRIDAY.value -> "周五"
            DayOfWeek.SATURDAY.value -> "周六"
            DayOfWeek.SUNDAY.value -> "周日"
            else -> ""
        }
    }
}

class ReminderRepository(context: Context) {

    private val prefs = context.getSharedPreferences("daily_reminders_store", Context.MODE_PRIVATE)
    private val _reminders = MutableStateFlow(loadInitial())
    val reminders: StateFlow<List<DailyReminder>> = _reminders.asStateFlow()

    private fun loadInitial(): List<DailyReminder> {
        val raw = prefs.getString(KEY_ITEMS, null)
        if (raw == null) {
            val defaults = listOf(
                DailyReminder(
                    id = 1001L,
                    title = "晨间日程与天气确认",
                    message = "喝杯温水，查看今日安排与出行天气",
                    hour = 8,
                    minute = 30,
                    repeatDays = DailyReminder.ALL_DAYS,
                    enabled = false,
                ),
                DailyReminder(
                    id = 1002L,
                    title = "晚间复盘与明日准备",
                    message = "花 5 分钟整理今天的完成事项，早点休息",
                    hour = 21,
                    minute = 30,
                    repeatDays = DailyReminder.WORK_DAYS,
                    enabled = false,
                ),
            )
            persist(defaults)
            return defaults
        }
        return parseJson(raw)
    }

    fun getAll(): List<DailyReminder> = _reminders.value

    fun findById(id: Long): DailyReminder? = _reminders.value.firstOrNull { it.id == id }

    fun upsert(reminder: DailyReminder): DailyReminder {
        val list = _reminders.value.toMutableList()
        val idx = list.indexOfFirst { it.id == reminder.id }
        val normalized = if (reminder.id <= 0L) {
            reminder.copy(id = System.currentTimeMillis())
        } else {
            reminder
        }
        if (idx >= 0) {
            list[idx] = normalized
        } else {
            list.add(normalized)
        }
        val sorted = list.sortedWith(compareBy<DailyReminder> { it.hour }.thenBy { it.minute })
        persist(sorted)
        _reminders.value = sorted
        return normalized
    }

    fun toggle(id: Long, enabled: Boolean): DailyReminder? {
        val current = findById(id) ?: return null
        return upsert(current.copy(enabled = enabled))
    }

    fun delete(id: Long) {
        val updated = _reminders.value.filterNot { it.id == id }
        persist(updated)
        _reminders.value = updated
    }

    private fun persist(items: List<DailyReminder>) {
        val array = JSONArray()
        items.forEach { item ->
            val days = JSONArray()
            item.repeatDays.sorted().forEach { days.put(it) }
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("message", item.message)
                    put("hour", item.hour)
                    put("minute", item.minute)
                    put("repeatDays", days)
                    put("enabled", item.enabled)
                }
            )
        }
        prefs.edit().putString(KEY_ITEMS, array.toString()).apply()
    }

    private fun parseJson(raw: String): List<DailyReminder> {
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val daysJson = obj.optJSONArray("repeatDays")
                    val days = mutableSetOf<Int>()
                    if (daysJson != null) {
                        for (j in 0 until daysJson.length()) {
                            days += daysJson.getInt(j)
                        }
                    }
                    add(
                        DailyReminder(
                            id = obj.getLong("id"),
                            title = obj.getString("title"),
                            message = obj.optString("message", ""),
                            hour = obj.getInt("hour"),
                            minute = obj.getInt("minute"),
                            repeatDays = days,
                            enabled = obj.optBoolean("enabled", true),
                        )
                    )
                }
            }.sortedWith(compareBy<DailyReminder> { it.hour }.thenBy { it.minute })
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val KEY_ITEMS = "reminders_json_v1"
    }
}
