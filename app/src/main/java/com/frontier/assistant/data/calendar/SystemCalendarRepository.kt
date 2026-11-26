package com.frontier.assistant.data.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

data class CalendarEventItem(
    val id: Long,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val location: String?,
    val calendarColor: Int,
    val calendarName: String,
)

data class CalendarAccountInfo(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val color: Int,
)

class SystemCalendarRepository(private val context: Context) {

    fun hasCalendarPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR,
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun getAvailableCalendars(): List<CalendarAccountInfo> = withContext(Dispatchers.IO) {
        if (!hasCalendarPermission()) return@withContext emptyList()

        val result = mutableListOf<CalendarAccountInfo>()
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR,
        )

        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            projection,
            "${CalendarContract.Calendars.VISIBLE} = 1",
            null,
            null,
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
            val accountIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
            val colorIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_COLOR)

            while (cursor.moveToNext()) {
                result += CalendarAccountInfo(
                    id = cursor.getLong(idIdx),
                    displayName = cursor.getString(nameIdx).orEmpty().ifBlank { "未命名日历" },
                    accountName = cursor.getString(accountIdx).orEmpty(),
                    color = cursor.getInt(colorIdx),
                )
            }
        }
        result
    }

    suspend fun getTodayEvents(excludedCalendarIds: Set<Long> = emptySet()): List<CalendarEventItem> =
        withContext(Dispatchers.IO) {
            if (!hasCalendarPermission()) return@withContext emptyList()

            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val startOfDay = today.atStartOfDay(zone).toInstant().toEpochMilli()
            val endOfDay = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1

            // 扩大一点查询范围以覆盖 UTC 存储的全天日程，再在内存中精确过滤当天
            val queryStart = startOfDay - 24L * 60 * 60 * 1000
            val queryEnd = endOfDay + 24L * 60 * 60 * 1000

            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, queryStart)
            ContentUris.appendId(builder, queryEnd)

            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.ALL_DAY,
                CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.DISPLAY_COLOR,
                CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
                CalendarContract.Instances.CALENDAR_ID,
            )

            val events = mutableListOf<CalendarEventItem>()
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                val locIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_LOCATION)
                val colorIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DISPLAY_COLOR)
                val calNameIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)
                val calIdIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_ID)

                while (cursor.moveToNext()) {
                    val calId = cursor.getLong(calIdIdx)
                    if (calId in excludedCalendarIds) continue

                    val allDay = cursor.getInt(allDayIdx) == 1
                    val begin = cursor.getLong(beginIdx)
                    val end = cursor.getLong(endIdx)

                    val isToday = if (allDay) {
                        val startDateUtc = Instant.ofEpochMilli(begin).atZone(ZoneOffset.UTC).toLocalDate()
                        val endDateUtc = Instant.ofEpochMilli((end - 1).coerceAtLeast(begin))
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                        !today.isBefore(startDateUtc) && !today.isAfter(endDateUtc)
                    } else {
                        begin <= endOfDay && end >= startOfDay
                    }

                    if (!isToday) continue

                    events += CalendarEventItem(
                        id = cursor.getLong(idIdx),
                        title = cursor.getString(titleIdx).orEmpty().ifBlank { "无标题日程" },
                        startMillis = begin,
                        endMillis = end,
                        allDay = allDay,
                        location = cursor.getString(locIdx)?.takeIf { it.isNotBlank() },
                        calendarColor = cursor.getInt(colorIdx),
                        calendarName = cursor.getString(calNameIdx).orEmpty(),
                    )
                }
            }

            events.sortedWith(compareByDescending<CalendarEventItem> { it.allDay }.thenBy { it.startMillis })
        }
}
