package com.example.myapplication

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BarOrange = Color(0xFFD9480F)
@Composable
private fun tabs(): List<String> = listOf(
    stringResource(R.string.rs_tab_home),
    stringResource(R.string.rs_tab_planner),
    stringResource(R.string.rs_tab_projects),
    stringResource(R.string.rs_tab_calendar),
    stringResource(R.string.rs_tab_profile)
)

@Composable
fun AppShell(email: String, onLogoutClick: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf(0) }
    var showNotifications by rememberSaveable { mutableStateOf(false) }
    var showAlertSettings by rememberSaveable { mutableStateOf(false) }
    // A value here means we are inside the pomodoro screen
    var pomodoroTask by remember { mutableStateOf<String?>(null) }
    var showReport by remember { mutableStateOf(false) }
    val timerState by PomodoroEngine.state.collectAsState()

    val context = LocalContext.current

    // Alerts are rescheduled on every task change
    DisposableEffect(Unit) {
        PomodoroNotifications.ensureChannels(context)
        TaskNotifications.ensureChannels(context)
        val registration = TaskRepo.listen { tasks ->
            TaskAlertScheduler.syncAll(context, tasks)
        }
        onDispose { registration?.remove() }
    }

    // Notification permission: without it there is no reminder and no morning summary
    if (Build.VERSION.SDK_INT >= 33) {
        val permissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { }
        LaunchedEffect(Unit) {
            if (!TaskNotifications.canPost(context)) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
    // Hardware back: step back one screen at a time, exit only from Home
    val canGoBack = pomodoroTask != null || showReport || showNotifications ||
            showAlertSettings || selected != 0
    BackHandler(enabled = canGoBack) {
        when {
            pomodoroTask != null -> pomodoroTask = null
            showReport -> showReport = false
            showNotifications -> showNotifications = false
            showAlertSettings -> showAlertSettings = false
            selected != 0 -> selected = 0
        }
    }

    if (pomodoroTask != null) {
        PomodoroScreen(
            taskTitle = pomodoroTask ?: "",
            onBack = { pomodoroTask = null }
        )
        return
    }

    if (showReport) {
        WeeklyReportScreen(onBack = { showReport = false })
        return
    }

    if (showNotifications) {
        NotificationsScreen(onBack = { showNotifications = false })
        return
    }
    if (showAlertSettings) {
        TaskAlertSettingsScreen(onBack = { showAlertSettings = false })
        return
    }

    Scaffold(
        bottomBar = {
            BottomBar(selected = selected, onSelect = { selected = it })
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selected) {
                0 -> HomeScreen(
                    email = email,
                    onLogoutClick = onLogoutClick,
                    onBellClick = { showNotifications = true },
                    onOpenReport = { showReport = true }
                )
                1 -> PlannerScreen(
                    onBellClick = { showNotifications = true },
                    onStartPomodoro = { title -> pomodoroTask = title }
                )
                2 -> NotesScreen()
                3 -> CalendarScreen(onStartPomodoro = { title -> pomodoroTask = title })
                4 -> ProfileScreen(email = email, onLogoutClick = onLogoutClick, onOpenAlerts = { showAlertSettings = true })
                else -> PlaceholderScreen(tabs()[selected])
            }

            // Small bar at the bottom while the timer runs; tapping it goes back to the timer
            if (timerState.active) {
                TimerPill(
                    state = timerState,
                    onClick = { pomodoroTask = timerState.taskTitle },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                )
            }
        }
    }
}

@Composable
private fun TimerPill(state: PomodoroState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = AppColors.card,
        shadowElevation = 6.dp,
        shape = RoundedCornerShape(50),
        modifier = modifier.clickable { onClick() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (state.running) Color(0xFF2E7D32) else Color.Gray)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (state.phase == PomodoroPhase.Break) stringResource(R.string.rs_timer_break)
                else stringResource(R.string.rs_timer_work),
                fontSize = 12.sp,
                color = Color.Gray
            )
            Spacer(Modifier.width(8.dp))
            Text(
                pomodoroClock(state.remainingMs),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = BarOrange
            )
        }
    }
}

@Composable
private fun NotificationsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var list by remember { mutableStateOf(NotificationStore.all(context)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Text(stringResource(R.string.rs_back), color = BarOrange)
            }
            Spacer(Modifier.weight(1f))
            if (list.isNotEmpty()) {
                TextButton(onClick = {
                    NotificationStore.clear(context)
                    list = NotificationStore.all(context)
                }) {
                    Text(
                        if (Lang.isArabic) "مسح الكل" else "Clear all",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.rs_notifications_title),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(16.dp))

        if (list.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.rs_no_notifications), color = Color.Gray)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(list) { item ->
                    NotificationRow(item)
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(item: NotificationStore.Item) {
    Surface(
        color = AppColors.card,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 5.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        when (item.kind) {
                            "daily" -> Color(0xFF1E88E5)
                            "place" -> Color(0xFF43A047)
                            else -> BarOrange
                        }
                    )
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                if (item.body.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(item.body, fontSize = 13.sp, color = Color.Gray)
                }
                Spacer(Modifier.height(6.dp))
                Text(notificationStamp(item.at), fontSize = 11.sp, color = Color.Gray)
            }
        }
    }
}

private fun notificationStamp(at: Long): String {
    if (at <= 0L) return ""
    return try {
        java.text.SimpleDateFormat("d MMM · h:mm a", java.util.Locale.getDefault())
            .format(java.util.Date(at))
    } catch (e: Exception) {
        ""
    }
}

@Composable
private fun BottomBar(selected: Int, onSelect: (Int) -> Unit) {
    Surface(color = AppColors.bar, shadowElevation = 8.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 8.dp)
        ) {
            val tabLabels = tabs()
            for (i in tabLabels.indices) {
                val isSelected = i == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (isSelected) BarOrange else Color.Transparent)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        tabLabels[i],
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) BarOrange else Color.Gray
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.rs_coming_soon, title), color = Color.Gray)
    }
}
