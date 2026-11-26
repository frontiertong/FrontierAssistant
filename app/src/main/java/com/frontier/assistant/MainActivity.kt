package com.frontier.assistant

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.frontier.assistant.data.weather.CityOption
import com.frontier.assistant.ui.AssistantViewModel
import com.frontier.assistant.ui.components.HyperFloatingBottomBar
import com.frontier.assistant.ui.components.HyperNavDestination
import com.frontier.assistant.ui.screens.RemindersScreen
import com.frontier.assistant.ui.screens.SettingsScreen
import com.frontier.assistant.ui.screens.TodayScreen
import com.frontier.assistant.ui.theme.HyperAssistantTheme
import com.frontier.assistant.ui.theme.HyperTheme

class MainActivity : ComponentActivity() {

    private val viewModel: AssistantViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            HyperAssistantTheme {
                FrontierAssistantRoot(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FrontierAssistantRoot(viewModel: AssistantViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsState()
    val reminders by viewModel.reminders.collectAsState()

    var currentTab by remember { mutableStateOf("today") }
    var showCityPicker by remember { mutableStateOf(false) }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshPermissions()
        viewModel.refreshCalendar()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshPermissions()
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grantedMap ->
        val granted = grantedMap.values.any { it }
        viewModel.refreshPermissions()
        viewModel.setAutoLocation(granted)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
                viewModel.refreshCalendar()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openAppSettings = {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )
        context.startActivity(intent)
    }

    val openExactAlarmSettings = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            context.startActivity(intent)
        } else {
            openAppSettings()
        }
    }

    val requestNotificationPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openAppSettings()
        }
    }

    val destinations = remember {
        listOf(
            HyperNavDestination("today", "今日", Icons.Rounded.WbSunny),
            HyperNavDestination("reminders", "提醒", Icons.Rounded.NotificationsActive),
            HyperNavDestination("settings", "设置", Icons.Rounded.Tune),
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(targetState = currentTab, label = "main_tab_crossfade") { tab ->
            when (tab) {
                "today" -> TodayScreen(
                    uiState = uiState,
                    reminders = reminders,
                    onRefresh = { viewModel.refreshAll() },
                    onRequestCalendarPermission = {
                        calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                    },
                    onOpenCityPicker = { showCityPicker = true },
                    onNavigateToReminders = { currentTab = "reminders" },
                )

                "reminders" -> RemindersScreen(
                    uiState = uiState,
                    reminders = reminders,
                    onSaveReminder = { viewModel.saveReminder(it) },
                    onToggleReminder = { id, enabled -> viewModel.toggleReminder(id, enabled) },
                    onDeleteReminder = { viewModel.deleteReminder(it) },
                    onTestNotification = { viewModel.sendTestNotification(it) },
                    onRequestNotificationPermission = requestNotificationPermission,
                    onOpenExactAlarmSettings = openExactAlarmSettings,
                )

                "settings" -> SettingsScreen(
                    uiState = uiState,
                    onOpenCityPicker = { showCityPicker = true },
                    onToggleAutoLocation = { enabled ->
                        if (enabled && !uiState.hasLocationPermission) {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                )
                            )
                        } else {
                            viewModel.setAutoLocation(enabled)
                        }
                    },
                    onRequestCalendarPermission = {
                        calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                    },
                    onRequestNotificationPermission = requestNotificationPermission,
                    onOpenExactAlarmSettings = openExactAlarmSettings,
                    onOpenAppSettings = openAppSettings,
                )
            }
        }

        HyperFloatingBottomBar(
            destinations = destinations,
            selectedId = currentTab,
            onSelect = { currentTab = it },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    if (showCityPicker) {
        CityPickerSheet(
            cities = viewModel.presetCities,
            selected = uiState.selectedCity,
            onSelect = { city ->
                viewModel.selectCity(city)
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CityPickerSheet(
    cities: List<CityOption>,
    selected: CityOption,
    onSelect: (CityOption) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = HyperTheme.colors.card,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "选择天气城市",
                style = MaterialTheme.typography.titleLarge,
                color = HyperTheme.colors.textPrimary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                cities.forEach { city ->
                    val isSelected = city.name == selected.name
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isSelected) HyperTheme.colors.accent else HyperTheme.colors.cardSubtle
                            )
                            .clickable { onSelect(city) }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = city.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) Color.White else HyperTheme.colors.textPrimary,
                        )
                    }
                }
            }
        }
    }
}
