package com.example.myapplication

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import java.util.Locale
import androidx.compose.ui.platform.LocalContext

private val Orange = Color(0xFFD9480F)
private val OrangeLight: Color get() = AppColors.orangeTint
private val RedLight: Color get() = AppColors.redTint
private val GreenLight: Color get() = AppColors.greenTint

// Today index in the week: 0 = Saturday ... 6 = Friday
private fun todayIndex(): Int {
    val d = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) // Sunday = 1 ... Saturday = 7
    return d % 7
}

@Composable
private fun greeting(): String {
    val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return if (h < 12) stringResource(R.string.rs_greeting_morning)
    else if (h < 18) stringResource(R.string.rs_greeting_afternoon)
    else stringResource(R.string.rs_greeting_evening)
}

private fun homeTime(t: String): String {
    if (t.isEmpty()) return ""
    val parts = t.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: return t
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val suffix = when {
        h < 12 -> if (Lang.isArabic) "ص" else "AM"
        else -> if (Lang.isArabic) "م" else "PM"
    }
    val h12 = if (h % 12 == 0) 12 else h % 12
    return String.format(Locale.US, "%d:%02d %s", h12, m, suffix)
}

// Today: by date when present, by weekday for old tasks without a date
private fun isToday(task: PlannerTask, todayEpoch: Long, todayWeekday: Int): Boolean {
    return if (task.date >= 0) task.date == todayEpoch else task.day == todayWeekday
}

// A task with a place is a place task: it shows in "By place", not in a day
private fun hasPlace(t: PlannerTask): Boolean =
    t.placeName.isNotBlank() || t.lat != 0.0 || t.lng != 0.0

@Composable
fun HomeScreen(
    email: String,
    onLogoutClick: () -> Unit,
    onBellClick: () -> Unit = {},
    onOpenReport: () -> Unit = {}
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        ProfileRepo.load(
            onResult = { name = it?.name ?: "" },
            onError = { },
            context = context
        )
    }

    val tasks = remember { mutableStateListOf<PlannerTask>() }
    var pendingDelete by remember { mutableStateOf<PlannerTask?>(null) }
    pendingDelete?.let { doomed ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete task?") },
            text = { Text("This task will be deleted permanently.") },
            confirmButton = {
                TextButton(onClick = {
                    TaskRepo.delete(doomed.id)
                    pendingDelete = null
                }) { Text("Delete", color = Color(0xFFC62828)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }

    DisposableEffect(Unit) {
        val registration = TaskRepo.listen { list ->
            tasks.clear()
            tasks.addAll(list.sortedBy { it.time })
        }
        onDispose { registration?.remove() }
    }

    val today = todayIndex()
    val todayEpoch = TaskStats.today()
    val weekStart = todayEpoch - today
    val weekEnd = weekStart + 6


    var points = 0
    var doneCount = 0
    var totalCount = 0
    var todayLeft = 0
    var overdue = 0
    var upcoming = 0
    var nextTask: PlannerTask? = null

    for (t in tasks) {
        points += TaskStats.totalPoints(t)
        if (hasPlace(t)) continue
        val scheduled = t.date >= 0 || t.day != -1

        if (scheduled) {
            val inThisWeek = if (t.date >= 0) t.date in weekStart..weekEnd else true
            if (inThisWeek) {
                totalCount += 1
                if (t.done) doneCount += 1
            }

            if (!t.done && isToday(t, todayEpoch, today)) todayLeft += 1
            if (!t.done && t.date >= 0 && t.date < todayEpoch) overdue += 1
            if (!t.done && t.date < 0 && t.day < today) overdue += 1
            val isFuture = if (t.date >= 0) t.date > todayEpoch else t.day > today
            if (!t.done && isFuture) {
                upcoming += 1
                val current = nextTask
                if (current == null) {
                    nextTask = t
                } else {
                    val better = if (t.date >= 0 && current.date >= 0) t.date < current.date else t.day < current.day
                    if (better) nextTask = t
                }
            }
        }
    }

    val placeGroups = tasks
        .filter { hasPlace(it) }
        .groupBy { it.placeName.trim() }



    val percent = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount

    val streak = TaskStats.streak(tasks)
    val todayPoints = TaskStats.pointsToday(tasks)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Notifications,
                contentDescription = "Notifications",
                tint = Orange,
                modifier = Modifier.clickable { onBellClick() }
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(OrangeLight)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text("$points pts", color = Orange, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(greeting() + ", " + name, color = Color.Gray)
        Text(stringResource(R.string.rs_home_title), fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Orange)
                .padding(20.dp)
        ) {
            Column {
                Text(stringResource(R.string.rs_home_weekly_completion), color = Color.White)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${(percent * 100).toInt()}%",
                        color = Color.White,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0x55FFFFFF))
                        ) {
                            if (percent > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(percent)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(R.string.rs_home_done_of_total, doneCount, totalCount), color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(todayLeft.toString(), "Today", OrangeLight, Orange, Modifier.weight(1f))
            StatCard(overdue.toString(), stringResource(R.string.rs_home_overdue), RedLight, Color(0xFFC62828), Modifier.weight(1f))
            StatCard(upcoming.toString(), stringResource(R.string.rs_home_upcoming), GreenLight, Color(0xFF2E7D32), Modifier.weight(1f))
        }

        Spacer(Modifier.height(12.dp))

        // Streak and today points
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(14.dp))
                    .background(AppColors.card)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.rs_home_streak_value, streak), color = Orange, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.rs_home_day_streak), color = Color.Gray, fontSize = 12.sp)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(14.dp))
                    .background(AppColors.card)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$todayPoints", color = Orange, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.rs_home_today_points), color = Color.Gray, fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onOpenReport,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(stringResource(R.string.rs_weekly_report), color = Orange, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(24.dp))

        Text(stringResource(R.string.rs_home_today_tasks), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        var hasToday = false
        for (t in tasks) {

            if (!hasPlace(t) && isToday(t, todayEpoch, today)) {
                hasToday = true
                TaskCard(
                    t,
                    onToggle = {
                        TaskRepo.update(
                            t.copy(
                                done = !t.done,
                                doneAt = if (t.done) 0L else System.currentTimeMillis()
                            )
                        )
                    },
                    onDelete = { pendingDelete = t }
                )
                Spacer(Modifier.height(10.dp))
            }

        }
        if (!hasToday) {
            EmptyBox(stringResource(R.string.rs_home_no_today))
        }

        if (placeGroups.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(stringResource(R.string.rs_home_by_place), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            for ((place, list) in placeGroups) {
                val placeLabel = if (place.isBlank()) stringResource(R.string.rs_place_set) else place
                Text(placeLabel, color = Orange, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                for (t in list) {
                    TaskCard(
                        t,
                        onToggle = {
                            TaskRepo.update(
                                t.copy(
                                    done = !t.done,
                                    doneAt = if (t.done) 0L else System.currentTimeMillis()
                                )
                            )
                        },
                        onDelete = { pendingDelete = t }
                    )
                    Spacer(Modifier.height(10.dp))
                }


            }
        }



        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.rs_home_up_next), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        val next = nextTask
        if (next == null) {
            EmptyBox(stringResource(R.string.rs_home_nothing_upcoming))
        } else {
            val nextDate = if (next.date >= 0) {
                val c = DateUtil.toCalendar(next.date)
                c.get(Calendar.DAY_OF_MONTH).toString() + "/" + (c.get(Calendar.MONTH) + 1)
            } else ""
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(RedLight)
                    .padding(16.dp)
            ) {
                Column {
                    Text(next.title, fontWeight = FontWeight.Bold)
                    val sub = (if (nextDate.isNotEmpty()) nextDate + " · " else "") +
                            (if (next.time.isNotEmpty()) homeTime(next.time) + " · " else "") +
                            stringResource(R.string.rs_home_points, TaskStats.totalPoints(next))
                    Text(sub, color = Color.Gray, fontSize = 13.sp)
                }
            }
        }

    }
}

@Composable
private fun EmptyBox(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(14.dp))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(message, color = Color.Gray)
    }
}

@Composable
private fun StatCard(number: String, label: String, bg: Color, fg: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(number, color = fg, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(label, color = fg, fontSize = 13.sp)
    }
}

@Composable
private fun TaskCard(task: PlannerTask, onToggle: () -> Unit, onDelete: (() -> Unit)? = null) {
    val chipBg = when (task.priority) {
        "High" -> Color(0xFFFFD9D9)
        "Medium" -> Color(0xFFFBD9B8)
        else -> Color(0xFFCFF2DC)
    }
    val chipFg = when (task.priority) {
        "High" -> Color(0xFFC62828)
        "Medium" -> Color(0xFFB45309)
        else -> Color(0xFF2E7D32)
    }
    val total = TaskStats.totalPoints(task)
    var sub = (if (task.time.isNotEmpty()) homeTime(task.time) + " · " else "") +
        (if (task.done) stringResource(R.string.rs_home_points_earned, total)
        else stringResource(R.string.rs_home_points, total))
    if (task.isSplit) sub = sub + " · " + task.doneSteps + "/" + task.subtasks.size + " steps"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (task.done) Color(0xFF2ECC71) else Color.Transparent)
                .border(1.5.dp, if (task.done) Color(0xFF2ECC71) else Color.Gray, RoundedCornerShape(6.dp))
                .clickable { onToggle() }
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                task.title,
                fontWeight = FontWeight.Bold,
                color = if (task.done) Color.Gray else Color.Unspecified
            )
            Text(sub, color = Color.Gray, fontSize = 12.sp)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(chipBg)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(task.priority, color = chipFg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        if (onDelete != null) {
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onDelete?.invoke() }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("×", color = Color(0xFFC62828), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
