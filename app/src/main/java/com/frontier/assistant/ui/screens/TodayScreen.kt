package com.frontier.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frontier.assistant.data.calendar.CalendarEventItem
import com.frontier.assistant.data.reminder.DailyReminder
import com.frontier.assistant.data.weather.WeatherConditionType
import com.frontier.assistant.data.weather.WeatherSnapshot
import com.frontier.assistant.ui.AssistantUiState
import com.frontier.assistant.ui.components.HyperCard
import com.frontier.assistant.ui.components.HyperLargeHeader
import com.frontier.assistant.ui.components.HyperSectionHeader
import com.frontier.assistant.ui.theme.HyperTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(
    uiState: AssistantUiState,
    reminders: List<DailyReminder>,
    onRefresh: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onNavigateToReminders: () -> Unit,
) {
    val today = remember { LocalDate.now() }
    val dateTitle = remember(today) { "${today.monthValue}月${today.dayOfMonth}日" }
    val subtitle = remember(today) {
        val weekday = DailyReminder.dayShortLabel(today.dayOfWeek.value)
        val greeting = when (LocalTime.now().hour) {
            in 5..10 -> "早上好"
            in 11..13 -> "中午好"
            in 14..17 -> "下午好"
            in 18..22 -> "晚上好"
            else -> "夜深了"
        }
        "$weekday · $greeting"
    }

    val todayActiveReminders = remember(reminders, today) {
        val dow = today.dayOfWeek.value
        reminders.filter { it.enabled && (it.repeatDays.isEmpty() || dow in it.repeatDays) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(HyperTheme.colors.canvas)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            HyperLargeHeader(
                title = dateTitle,
                subtitle = subtitle,
                trailing = {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(HyperTheme.colors.card),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "刷新",
                            tint = HyperTheme.colors.textPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
            )
        }

        // 1. 澎湃 OS 3 风格天气大卡片
        item {
            WeatherHeroCard(
                weather = uiState.weather,
                isLoading = uiState.isLoadingWeather,
                error = uiState.weatherError,
                cityName = uiState.selectedCity.name,
                onCityClick = onOpenCityPicker,
                onRetry = onRefresh,
            )
        }

        // 2. 今日系统日历日程卡片
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HyperSectionHeader(
                    title = "今日日程",
                    trailingText = if (uiState.hasCalendarPermission) {
                        "${uiState.calendarEvents.size} 项"
                    } else {
                        "需要权限"
                    },
                )

                if (!uiState.hasCalendarPermission) {
                    CalendarPermissionCard(onRequest = onRequestCalendarPermission)
                } else if (uiState.isLoadingCalendar) {
                    HyperCard {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                color = HyperTheme.colors.accent,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                } else if (uiState.calendarEvents.isEmpty()) {
                    HyperCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(HyperTheme.colors.accentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = HyperTheme.colors.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = "今日暂无系统日历日程",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = HyperTheme.colors.textPrimary,
                                )
                                Text(
                                    text = "在手机日历中添加日程后将自动同步到这里",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HyperTheme.colors.textSecondary,
                                )
                            }
                        }
                    }
                } else {
                    HyperCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)) {
                        uiState.calendarEvents.forEachIndexed { index, event ->
                            CalendarEventRow(event = event)
                            if (index < uiState.calendarEvents.lastIndex) {
                                HorizontalDivider(
                                    color = HyperTheme.colors.divider,
                                    thickness = 0.7.dp,
                                    modifier = Modifier.padding(vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. 今日定点推送概览卡片
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HyperSectionHeader(
                    title = "今日定点推送",
                    trailingText = "管理全部",
                    onTrailingClick = onNavigateToReminders,
                )

                HyperCard(onClick = onNavigateToReminders) {
                    if (todayActiveReminders.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(HyperTheme.colors.cardSubtle),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = HyperTheme.colors.textSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = "尚未开启今日定点推送",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = HyperTheme.colors.textPrimary,
                                )
                                Text(
                                    text = "点击前往“提醒”页开启或新建每日推送",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HyperTheme.colors.textSecondary,
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            todayActiveReminders.take(3).forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = item.formattedTime(),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = HyperTheme.colors.accent,
                                        )
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = HyperTheme.colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = item.repeatSummary(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HyperTheme.colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherHeroCard(
    weather: WeatherSnapshot?,
    isLoading: Boolean,
    error: String?,
    cityName: String,
    onCityClick: () -> Unit,
    onRetry: () -> Unit,
) {
    val gradientColors = remember(weather?.conditionType) {
        when (weather?.conditionType) {
            WeatherConditionType.CLEAR -> listOf(Color(0xFF1F87FF), Color(0xFF5AB8FF))
            WeatherConditionType.PARTLY_CLOUDY -> listOf(Color(0xFF3A7BD5), Color(0xFF69A8E6))
            WeatherConditionType.CLOUDY, WeatherConditionType.FOG -> listOf(Color(0xFF5D738A), Color(0xFF8399AE))
            WeatherConditionType.RAIN, WeatherConditionType.THUNDERSTORM -> listOf(Color(0xFF39507A), Color(0xFF5C77A6))
            WeatherConditionType.SNOW -> listOf(Color(0xFF5A84B8), Color(0xFF8BB2DC))
            null -> listOf(Color(0xFF2186F5), Color(0xFF5EB3FF))
        }
    }

    val weatherIcon = when (weather?.conditionType) {
        WeatherConditionType.CLEAR -> Icons.Rounded.WbSunny
        WeatherConditionType.RAIN -> Icons.Rounded.WaterDrop
        WeatherConditionType.THUNDERSTORM -> Icons.Rounded.Thunderstorm
        else -> Icons.Rounded.Cloud
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(gradientColors))
            .padding(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .clickable(onClick = onCityClick)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = weather?.cityName ?: cityName,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                }

                Icon(
                    imageVector = weatherIcon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(28.dp),
                )
            }

            if (isLoading && weather == null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 12.dp),
                ) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "正在获取实时天气...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                    )
                }
            } else if (weather == null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = error ?: "天气数据暂不可用",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                    )
                    Text(
                        text = "点击重试",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                            .clickable(onClick = onRetry)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = "${weather.currentTemp}",
                            fontSize = 56.sp,
                            lineHeight = 58.sp,
                            fontWeight = FontWeight.Light,
                            color = Color.White,
                            style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                        )
                        Text(
                            text = "°",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Light,
                            color = Color.White,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = weather.conditionLabel,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${weather.minTemp}° / ${weather.maxTemp}°  ·  湿度 ${weather.humidity}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                    }
                }

                // 天气提醒胶囊条
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = weather.advice,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarPermissionCard(onRequest: () -> Unit) {
    HyperCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "授权读取手机日历",
                style = MaterialTheme.typography.titleMedium,
                color = HyperTheme.colors.textPrimary,
            )
            Text(
                text = "FrontierAssistant 仅在本地读取你的今日日历日程用于首页展示，不会上传任何个人隐私数据。",
                style = MaterialTheme.typography.bodyMedium,
                color = HyperTheme.colors.textSecondary,
            )
            Button(
                onClick = onRequest,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = HyperTheme.colors.accent),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            ) {
                Text(text = "立即授权", color = Color.White)
            }
        }
    }
}

@Composable
private fun CalendarEventRow(event: CalendarEventItem) {
    val formatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()) }
    val zone = remember { ZoneId.systemDefault() }
    val timeLabel = remember(event) {
        if (event.allDay) {
            "全天"
        } else {
            val start = Instant.ofEpochMilli(event.startMillis).atZone(zone).format(formatter)
            val end = Instant.ofEpochMilli(event.endMillis).atZone(zone).format(formatter)
            "$start - $end"
        }
    }
    val barColor = if (event.calendarColor != 0) Color(event.calendarColor) else HyperTheme.colors.accent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(38.dp)
                .clip(CircleShape)
                .background(barColor),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleMedium,
                color = HyperTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val detail = buildString {
                append(timeLabel)
                if (!event.location.isNullOrBlank()) {
                    append("  ·  ")
                    append(event.location)
                } else if (event.calendarName.isNotBlank()) {
                    append("  ·  ")
                    append(event.calendarName)
                }
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = HyperTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
