package com.frontier.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.frontier.assistant.ui.AssistantUiState
import com.frontier.assistant.ui.components.HyperCard
import com.frontier.assistant.ui.components.HyperLargeHeader
import com.frontier.assistant.ui.components.HyperSectionHeader
import com.frontier.assistant.ui.components.HyperSwitch
import com.frontier.assistant.ui.theme.HyperTheme

@Composable
fun SettingsScreen(
    uiState: AssistantUiState,
    onOpenCityPicker: () -> Unit,
    onToggleAutoLocation: (Boolean) -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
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
                title = "设置",
                subtitle = "天气、权限与后台提醒设置",
            )
        }

        // 天气配置
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HyperSectionHeader(title = "天气与定位")
                HyperCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)) {
                    SettingsActionRow(
                        title = "当前默认城市",
                        subtitle = uiState.selectedCity.name,
                        badge = "切换",
                        badgeColor = HyperTheme.colors.accent,
                        onClick = onOpenCityPicker,
                    )
                    HorizontalDivider(
                        color = HyperTheme.colors.divider,
                        thickness = 0.7.dp,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "使用本机定位获取天气",
                                style = MaterialTheme.typography.titleMedium,
                                color = HyperTheme.colors.textPrimary,
                            )
                            Text(
                                text = "开启后自动获取所在位置天气，无法定位时显示默认城市",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HyperTheme.colors.textSecondary,
                            )
                        }
                        HyperSwitch(
                            checked = uiState.autoLocationEnabled,
                            onCheckedChange = onToggleAutoLocation,
                        )
                    }
                    HorizontalDivider(
                        color = HyperTheme.colors.divider,
                        thickness = 0.7.dp,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "天气数据说明",
                            style = MaterialTheme.typography.titleMedium,
                            color = HyperTheme.colors.textPrimary,
                        )
                        Text(
                            text = "实时气象数据由 Open-Meteo 提供，支持全国主要城市与当前位置自动更新。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HyperTheme.colors.textSecondary,
                        )
                    }
                }
            }
        }

        // 权限状态
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HyperSectionHeader(title = "系统权限状态")
                HyperCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)) {
                    SettingsActionRow(
                        title = "读取手机日历",
                        subtitle = "用于开屏展示今日日程",
                        badge = if (uiState.hasCalendarPermission) "已授权" else "去授权",
                        badgeColor = if (uiState.hasCalendarPermission) HyperTheme.colors.success else HyperTheme.colors.warning,
                        onClick = if (uiState.hasCalendarPermission) onOpenAppSettings else onRequestCalendarPermission,
                    )
                    HorizontalDivider(
                        color = HyperTheme.colors.divider,
                        thickness = 0.7.dp,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                    SettingsActionRow(
                        title = "通知推送权限",
                        subtitle = "用于每日定点事件推送",
                        badge = if (uiState.hasNotificationPermission) "已开启" else "去开启",
                        badgeColor = if (uiState.hasNotificationPermission) HyperTheme.colors.success else HyperTheme.colors.warning,
                        onClick = if (uiState.hasNotificationPermission) onOpenAppSettings else onRequestNotificationPermission,
                    )
                    HorizontalDivider(
                        color = HyperTheme.colors.divider,
                        thickness = 0.7.dp,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                    SettingsActionRow(
                        title = "精确闹钟权限",
                        subtitle = "保证定点提醒准时触发",
                        badge = if (uiState.canScheduleExactAlarms) "已允许" else "去设置",
                        badgeColor = if (uiState.canScheduleExactAlarms) HyperTheme.colors.success else HyperTheme.colors.warning,
                        onClick = onOpenExactAlarmSettings,
                    )
                }
            }
        }

        // 澎湃 OS 后台提醒建议
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HyperSectionHeader(title = "后台准时提醒建议")
                HyperCard(onClick = onOpenAppSettings) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "保持定时提醒准时送达",
                            style = MaterialTheme.typography.titleMedium,
                            color = HyperTheme.colors.textPrimary,
                        )
                        Text(
                            text = "点击前往应用设置，将「省电策略」设为「无限制」并开启「自启动」，息屏或重启后也能准时收到提醒。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HyperTheme.colors.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    badge: String,
    badgeColor: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = HyperTheme.colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = HyperTheme.colors.textSecondary,
            )
        }
        Text(
            text = badge,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = badgeColor,
            modifier = Modifier
                .clip(CircleShape)
                .background(badgeColor.copy(alpha = 0.12f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
