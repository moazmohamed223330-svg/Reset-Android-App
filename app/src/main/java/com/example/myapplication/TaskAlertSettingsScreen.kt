package com.example.myapplication

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private val StOrange = Color(0xFFD9480F)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskAlertSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    var defaultLead by remember { mutableStateOf(TaskAlertStore.defaultLead(context)) }
    var dailyEnabled by remember { mutableStateOf(TaskAlertStore.dailyEnabled(context)) }
    var dailyHour by remember { mutableStateOf(TaskAlertStore.dailyHour(context)) }
    var dailyMinute by remember { mutableStateOf(TaskAlertStore.dailyMinute(context)) }
    var showTimePicker by remember { mutableStateOf(false) }

    var hasFine by remember { mutableStateOf(GeofenceManager.hasFineLocation(context)) }
    var hasBackground by remember { mutableStateOf(GeofenceManager.hasBackgroundLocation(context)) }

    val fineLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        hasFine = GeofenceManager.hasFineLocation(context)
        hasBackground = GeofenceManager.hasBackgroundLocation(context)
        `TaskAlertScheduler`.syncAll(context, TaskAlertStore.loadCache(context))
    }

    fun refreshSchedule() {
        `TaskAlertScheduler`.syncAll(context, TaskAlertStore.loadCache(context))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.rs_back), color = StOrange) }
            Spacer(Modifier.weight(1f))
            Text(stringResource(R.string.rs_alert_settings_title), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(14.dp))
        AlertHealthCard()
        // Default reminder lead
        Surface(
            color = AppColors.card,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.rs_default_lead_title), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.rs_default_lead_note),
                    color = Color.Gray,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    for (option in listOf(0, 5, 10, 15, 30, 60)) {
                        val selected = defaultLead == option
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) StOrange else AppColors.orangeTint)
                                .clickable {
                                    defaultLead = option
                                    TaskAlertStore.setDefaultLead(context, option)
                                    refreshSchedule()
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                if (option == 0) stringResource(R.string.rs_on_time)
                                else stringResource(R.string.rs_minutes_short, option),
                                color = if (selected) Color.White else StOrange,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val value = (defaultLead - 5).coerceAtLeast(0)
                            defaultLead = value
                            TaskAlertStore.setDefaultLead(context, value)
                            refreshSchedule()
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("−", color = StOrange) }
                    Text(
                        if (defaultLead == 0) stringResource(R.string.rs_remind_on_time)
                        else stringResource(R.string.rs_remind_min_before, defaultLead),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    OutlinedButton(
                        onClick = {
                            val value = (defaultLead + 5).coerceAtMost(720)
                            defaultLead = value
                            TaskAlertStore.setDefaultLead(context, value)
                            refreshSchedule()
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("+", color = StOrange) }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Morning summary
        Surface(
            color = AppColors.card,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.rs_morning_title), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            stringResource(R.string.rs_morning_note),
                            color = Color.Gray,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = dailyEnabled,
                        onCheckedChange = {
                            dailyEnabled = it
                            TaskAlertStore.setDailyEnabled(context, it)
                            refreshSchedule()
                        },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = StOrange,
                            checkedThumbColor = Color.White,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color(0xFF6B6B6B)
                        )

                    )
                }
                if (dailyEnabled) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            stringResource(
                                R.string.rs_at_time,
                                String.format(Locale.US, "%02d:%02d", dailyHour, dailyMinute)
                            ),
                            color = StOrange
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Location permission
        Surface(
            color = AppColors.card,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.rs_location_title), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (hasFine && hasBackground)
                        stringResource(R.string.rs_location_ok)
                    else if (hasFine)
                        stringResource(R.string.rs_location_need_always)
                    else
                        stringResource(R.string.rs_location_need),
                    color = Color.Gray,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(10.dp))
                if (!hasFine) {
                    Button(
                        onClick = { fineLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) },
                        colors = ButtonDefaults.buttonColors(containerColor = StOrange),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.rs_allow_location), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                } else if (!hasBackground) {
                    Button(
                        onClick = { openAppSettings(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = StOrange),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.rs_choose_always), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.rs_how_to_always),
                        color = Color.Gray,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.rs_battery_note),
            color = Color.Gray,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(30.dp))
    }

    if (showTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = dailyHour,
            initialMinute = dailyMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(onClick = {
                    dailyHour = pickerState.hour
                    dailyMinute = pickerState.minute
                    TaskAlertStore.setDailyTime(context, pickerState.hour, pickerState.minute)
                    refreshSchedule()
                    showTimePicker = false
                }) { Text("OK", color = StOrange) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.rs_cancel), color = Color.Gray)
                }
            }
        )
    }
}
