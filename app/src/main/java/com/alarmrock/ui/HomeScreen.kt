package com.alarmrock.ui

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ToggleOn
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import com.alarmrock.alarm.AlarmOccurrenceCalculator
import com.alarmrock.data.AlarmEntity

@Composable
fun HomeScreen(
    viewModel: AlarmViewModel,
    onAddAlarm: () -> Unit,
    onSettings: () -> Unit,
    onStats: () -> Unit,
    onEditAlarm: (AlarmEntity) -> Unit,
    onChallengeSelect: () -> Unit
) {
    val alarms by viewModel.alarms.collectAsState()
    val operationError by viewModel.operationError.collectAsState()
    val exactAlarmAccessRequired by viewModel.exactAlarmAccessRequired.collectAsState()
    val context = LocalContext.current
    var notificationsEnabled by remember {
        mutableStateOf(hasNotificationPermission(context))
    }
    var notificationPermissionDenied by rememberSaveable { mutableStateOf(false) }
    val exactAlarmSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()
        viewModel.onExactAlarmPermissionResult(granted)
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsEnabled = granted && hasNotificationPermission(context)
        notificationPermissionDenied = !notificationsEnabled
    }
    val notificationSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        notificationsEnabled = hasNotificationPermission(context)
        notificationPermissionDenied = !notificationsEnabled
    }
    val nextAlarm = alarms
        .filter { it.enabled }
        .minByOrNull { AlarmOccurrenceCalculator.nextOccurrence(it) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onAddAlarm) {
                Icon(Icons.Default.Add, contentDescription = "Add alarm")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("WakeLock", style = MaterialTheme.typography.headlineMedium)
                    Text("Earn your wake-up", style = MaterialTheme.typography.bodyMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.clickable { onStats() })
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.clickable { onSettings() })
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Next wake-up", style = MaterialTheme.typography.labelLarge)
                    Text(
                        nextAlarm?.let { String.format("%02d:%02d", it.hour, it.minute) } ?: "--:--",
                        style = MaterialTheme.typography.displaySmall
                    )
                    Text("${alarms.size} alarms configured")
                }
            }

            operationError?.let { message ->
                Card(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = message, color = MaterialTheme.colorScheme.error)
                        if (exactAlarmAccessRequired) {
                            androidx.compose.material3.Button(
                                onClick = {
                                    exactAlarmSettingsLauncher.launch(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                }
                            ) {
                                Text("Grant exact alarm access")
                            }
                        }
                    }
                }
            }

            if (!notificationsEnabled) {
                Card(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Allow notifications so an alarm can show its challenge when it rings.")
                        androidx.compose.material3.Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !notificationPermissionDenied
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    notificationSettingsLauncher.launch(
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        }
                                    )
                                }
                            }
                        ) {
                            Text(
                                if (notificationPermissionDenied) {
                                    "Open notification settings"
                                } else {
                                    "Enable notifications"
                                }
                            )
                        }
                    }
                }
            }

            if (alarms.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("No alarms set yet")
                        Text("Create a wake-up challenge to start earning your morning.")
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(alarms) { alarm ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditAlarm(alarm) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = alarm.label, style = MaterialTheme.typography.titleLarge)
                                    Text(text = String.format("%02d:%02d", alarm.hour, alarm.minute))
                                    Text(text = "${alarm.challengeType} • ${alarm.difficulty}")
                                }
                                Switch(
                                    checked = alarm.enabled,
                                    onCheckedChange = { viewModel.toggleAlarm(alarm) }
                                )
                            }
                        }
                    }

                }
            }

            androidx.compose.material3.Button(
                onClick = onChallengeSelect,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {
                Text("Challenge library")
            }
        }
    }
}

private fun hasNotificationPermission(context: Context): Boolean {
    val runtimePermissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    return runtimePermissionGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
}
