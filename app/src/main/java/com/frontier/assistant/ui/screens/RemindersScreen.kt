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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frontier.assistant.data.reminder.DailyReminder
import com.frontier.assistant.ui.AssistantUiState
import com.frontier.assistant.ui.components.HyperCard
import com.frontier.assistant.ui.components.HyperLargeHeader
import com.frontier.assistant.ui.components.HyperSwitch
import com.frontier.assistant.ui.theme.HyperTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    uiState: AssistantUiState,
    reminders: List<DailyReminder>,
    onSaveReminder: (DailyReminder) -> Unit,
    onToggleReminder: (Long, Boolean) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onTestNotification: (DailyReminder) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
) {
    var editingReminder by remember { mutableStateOf<DailyReminder?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(HyperTheme.colors.canvas)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            HyperLargeHeader(
                title = "定点提醒",
                subtitle = "独立于系统日历的每日定时推送",
                trailing = {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(HyperTheme.colors.accent)
                            .clickable {
                                editingReminder = null
                                showEditor = true
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "新建",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "新建",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                        )
                    }
                },
            )
        }

        if (!uiState.hasNotificationPermission || !uiState.canScheduleExactAlarms) {
            item {
                HyperCard(containerColor = HyperTheme.colors.accentSoft) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "开启推送与精确闹钟权限",
                            style = MaterialTheme.typography.titleMedium,
                            color = HyperTheme.colors.textPrimary,
                        )
                        Text(
                            text = "为了保证每天按设定时间准时推送，请允许应用发送通知并开启精确闹钟权限。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HyperTheme.colors.textSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!uiState.hasNotificationPermission) {
                                Button(
                                    onClick = onRequestNotificationPermission,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = HyperTheme.colors.accent),
                                ) {
                                    Text("允许通知", color = Color.White)
                                }
                            }
                            if (!uiState.canScheduleExactAlarms) {
                                OutlinedButton(
                                    onClick = onOpenExactAlarmSettings,
                                    shape = CircleShape,
                                ) {
                                    Text("精确闹钟设置", color = HyperTheme.colors.accent)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (reminders.isEmpty()) {
            item {
                HyperCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = null,
                            tint = HyperTheme.colors.textTertiary,
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = "还没有定点提醒",
                            style = MaterialTheme.typography.titleMedium,
                            color = HyperTheme.colors.textPrimary,
                        )
                        Text(
                            text = "点击右上角“新建”添加你的每日固定推送",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HyperTheme.colors.textSecondary,
                        )
                    }
                }
            }
        } else {
            items(reminders, key = { it.id }) { reminder ->
                ReminderCard(
                    reminder = reminder,
                    onClick = {
                        editingReminder = reminder
                        showEditor = true
                    },
                    onToggle = { enabled -> onToggleReminder(reminder.id, enabled) },
                )
            }
        }
    }

    if (showEditor) {
        ReminderEditorSheet(
            initial = editingReminder,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                onSaveReminder(updated)
                showEditor = false
            },
            onDelete = editingReminder?.let { existing ->
                {
                    onDeleteReminder(existing.id)
                    showEditor = false
                }
            },
            onTest = { preview -> onTestNotification(preview) },
        )
    }
}

@Composable
private fun ReminderCard(
    reminder: DailyReminder,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    val contentAlpha = if (reminder.enabled) 1f else 0.48f

    HyperCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = reminder.formattedTime(),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                        color = HyperTheme.colors.textPrimary.copy(alpha = contentAlpha),
                    )
                    Text(
                        text = reminder.repeatSummary(),
                        style = MaterialTheme.typography.labelMedium,
                        color = HyperTheme.colors.accent.copy(alpha = contentAlpha),
                        modifier = Modifier.padding(bottom = 5.dp),
                    )
                }

                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = HyperTheme.colors.textPrimary.copy(alpha = contentAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (reminder.message.isNotBlank()) {
                    Text(
                        text = reminder.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = HyperTheme.colors.textSecondary.copy(alpha = contentAlpha),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HyperSwitch(
                checked = reminder.enabled,
                onCheckedChange = onToggle,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderEditorSheet(
    initial: DailyReminder?,
    onDismiss: () -> Unit,
    onSave: (DailyReminder) -> Unit,
    onDelete: (() -> Unit)?,
    onTest: (DailyReminder) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timePickerState = rememberTimePickerState(
        initialHour = initial?.hour ?: 9,
        initialMinute = initial?.minute ?: 0,
        is24Hour = true,
    )
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var message by remember(initial) { mutableStateOf(initial?.message ?: "") }
    var repeatDays by remember(initial) { mutableStateOf(initial?.repeatDays ?: DailyReminder.ALL_DAYS) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = HyperTheme.colors.card,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (initial == null) "新建每日定点提醒" else "编辑定点提醒",
                    style = MaterialTheme.typography.titleLarge,
                    color = HyperTheme.colors.textPrimary,
                )
                if (onDelete != null) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onDelete)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "删除",
                            tint = HyperTheme.colors.danger,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "删除",
                            style = MaterialTheme.typography.labelMedium,
                            color = HyperTheme.colors.danger,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                TimeInput(state = timePickerState)
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("提醒标题") },
                placeholder = { Text("例如：喝水 / 服药 / 晚间复盘") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("推送内容（可选）") },
                placeholder = { Text("通知栏中展示的补充说明") },
                maxLines = 2,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "重复周期",
                    style = MaterialTheme.typography.labelMedium,
                    color = HyperTheme.colors.textSecondary,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RepeatPresetChip("每天", repeatDays == DailyReminder.ALL_DAYS) {
                        repeatDays = DailyReminder.ALL_DAYS
                    }
                    RepeatPresetChip("工作日", repeatDays == DailyReminder.WORK_DAYS) {
                        repeatDays = DailyReminder.WORK_DAYS
                    }
                    RepeatPresetChip("周末", repeatDays == DailyReminder.WEEKEND_DAYS) {
                        repeatDays = DailyReminder.WEEKEND_DAYS
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val labels = listOf("一", "二", "三", "四", "五", "六", "日")
                    labels.forEachIndexed { idx, label ->
                        val dayVal = idx + 1
                        val selected = dayVal in repeatDays
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) HyperTheme.colors.accent else HyperTheme.colors.cardSubtle
                                )
                                .clickable {
                                    repeatDays = if (selected) repeatDays - dayVal else repeatDays + dayVal
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else HyperTheme.colors.textSecondary,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        onTest(
                            DailyReminder(
                                id = initial?.id ?: 9999L,
                                title = title.ifBlank { "定点提醒测试" },
                                message = message.ifBlank { "这是一条来自 FrontierAssistant 的测试推送" },
                                hour = timePickerState.hour,
                                minute = timePickerState.minute,
                                repeatDays = repeatDays,
                                enabled = true,
                            )
                        )
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("测试推送", color = HyperTheme.colors.accent)
                }

                Button(
                    onClick = {
                        val finalTitle = title.trim().ifBlank { "每日定点提醒" }
                        onSave(
                            DailyReminder(
                                id = initial?.id ?: 0L,
                                title = finalTitle,
                                message = message.trim(),
                                hour = timePickerState.hour,
                                minute = timePickerState.minute,
                                repeatDays = repeatDays,
                                enabled = true,
                            )
                        )
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = HyperTheme.colors.accent),
                    modifier = Modifier.weight(1.4f),
                ) {
                    Text("保存提醒", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun RepeatPresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) HyperTheme.colors.accentSoft else HyperTheme.colors.cardSubtle)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) HyperTheme.colors.accent else HyperTheme.colors.textSecondary,
        )
    }
}
