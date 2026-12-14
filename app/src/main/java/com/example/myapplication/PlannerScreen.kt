package com.example.myapplication

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.Calendar
import java.util.Locale

private val PlOrange = Color(0xFFD9480F)
private val PlOrangeLight: Color get() = AppColors.orangeTint
private val PlYellow: Color get() = AppColors.yellowTint

// The week starts on Saturday
private val dayNames = listOf("Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri")
private val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

private fun weekStart(weekOffset: Int): Calendar {
    val c = Calendar.getInstance()
    val todayIdx = c.get(Calendar.DAY_OF_WEEK) % 7
    c.add(Calendar.DAY_OF_MONTH, -todayIdx + weekOffset * 7)
    return c
}

private fun dayCalendar(weekOffset: Int, offset: Int): Calendar {
    val c = weekStart(weekOffset)
    c.add(Calendar.DAY_OF_MONTH, offset)
    return c
}

private fun labelFor(weekOffset: Int, offset: Int): String {
    val c = dayCalendar(weekOffset, offset)
    return monthNames[c.get(Calendar.MONTH)] + " " + c.get(Calendar.DAY_OF_MONTH)
}

private fun numberFor(weekOffset: Int, offset: Int): String {
    return dayCalendar(weekOffset, offset).get(Calendar.DAY_OF_MONTH).toString()
}

private fun dateFor(weekOffset: Int, offset: Int): Long {
    return DateUtil.epochDay(dayCalendar(weekOffset, offset))
}

// A dated task shows only on its day; an old undated task shows in the current week
private fun taskOnDay(t: PlannerTask, weekOffset: Int, i: Int): Boolean {
    return if (t.date >= 0) t.date == dateFor(weekOffset, i)
    else weekOffset == 0 && t.day == i
}

@Composable
fun PlannerScreen(
    onBellClick: () -> Unit = {},
    onStartPomodoro: (String) -> Unit = {}
) {
    var selectedDay by remember { mutableStateOf(Calendar.getInstance().get(Calendar.DAY_OF_WEEK) % 7) }
    var weekOffset by remember { mutableStateOf(0) }
    // -1 = no dialog, -2 = new task, otherwise the index of the task being edited
    var editingIndex by remember { mutableStateOf(-1) }
    var showAlertSettings by remember { mutableStateOf(false) }

    val tasks = remember { mutableStateListOf<PlannerTask>() }

    DisposableEffect(Unit) {
        val registration = TaskRepo.listen { list ->
            tasks.clear()
            tasks.addAll(list.sortedBy { it.time })
        }
        onDispose { registration?.remove() }
    }

    var planned = 0
    for (t in tasks) {
        for (i in 0..6) {
            if (!taskHasPlace(t) && taskOnDay(t, weekOffset, i)) planned += t.points
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Notifications,
                    contentDescription = "Notifications",
                    tint = PlOrange,
                    modifier = Modifier.clickable { onBellClick() }
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { showAlertSettings = true }) {
                    Text(stringResource(R.string.rs_alert_settings), color = PlOrange, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { weekOffset -= 1 }) { Text("<", fontSize = 24.sp, color = PlOrange) }
                Text(stringResource(R.string.rs_weekly_planner), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = { weekOffset += 1 }) { Text(">", fontSize = 24.sp, color = PlOrange) }
            }
            Text(
                stringResource(
                    R.string.rs_planner_week_range,
                    labelFor(weekOffset, 0),
                    labelFor(weekOffset, 6),
                    planned
                ),
                color = Color.Gray,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(PlYellow)
                    .padding(16.dp)
            ) {
                Text(stringResource(R.string.rs_general_tasks), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(
                    stringResource(R.string.rs_tap_to_schedule),
                    color = Color(0xFFB08900),
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))
                var hasGeneral = false
                for (i in tasks.indices) {
                    if (tasks[i].day == -1 && !taskHasPlace(tasks[i])) {
                        hasGeneral = true
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(AppColors.card)
                                .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(12.dp))
                                .clickable {
                                    TaskRepo.update(
                                        tasks[i].copy(day = selectedDay, date = dateFor(weekOffset, selectedDay))
                                    )
                                }
                                .padding(14.dp)
                        ) {
                            Text(tasks[i].title + "  ·  +" + tasks[i].points + " pts")
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
                if (!hasGeneral) {
                    Text(stringResource(R.string.rs_no_general_tasks), color = Color.Gray)
                }
            }
            Spacer(Modifier.height(20.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in dayNames.indices) {
                    val isSel = i == selectedDay
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSel) PlOrange else PlOrangeLight)
                            .clickable { selectedDay = i }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(dayNames[i], fontSize = 11.sp, color = if (isSel) Color.White else PlOrange)
                        Text(
                            numberFor(weekOffset, i),
                            fontWeight = FontWeight.Bold,
                            color = if (isSel) Color.White else PlOrange
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))

            Text(
                dayNames[selectedDay] + ", " + labelFor(weekOffset, selectedDay),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))

            var hasDayTasks = false
            for (i in tasks.indices) {
                if (!taskHasPlace(tasks[i]) && taskOnDay(tasks[i], weekOffset, selectedDay)) {

                    hasDayTasks = true
                    PlannerTaskCard(tasks[i], onClick = { editingIndex = i })
                    Spacer(Modifier.height(10.dp))
                }
            }
            if (!hasDayTasks) {
                Text(stringResource(R.string.rs_nothing_planned_day), color = Color.Gray)
            }
            Spacer(Modifier.height(80.dp))
        }

        FloatingActionButton(
            onClick = { editingIndex = -2 },
            containerColor = PlOrange,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.rs_add_task))
        }
    }

    val dialogOpen = editingIndex == -2 || (editingIndex >= 0 && editingIndex < tasks.size)
    if (dialogOpen) {
        val isNew = editingIndex == -2
        val current = if (isNew) {
            PlannerTask(
                title = "", time = "", priority = "Medium", points = 5,
                day = selectedDay, date = dateFor(weekOffset, selectedDay)
            )
        } else {
            tasks[editingIndex]
        }
        TaskDialog(
            task = current,
            isNew = isNew,
            onSave = { updated ->
                if (isNew) TaskRepo.add(updated) else TaskRepo.update(updated)
                editingIndex = -1
            },
            onStart = { startTitle ->
                editingIndex = -1
                onStartPomodoro(startTitle)
            },
            onPostpone = {
                val newDate = if (current.date >= 0) current.date + 1
                else dateFor(weekOffset, selectedDay) + 1
                val newCal = DateUtil.toCalendar(newDate)
                TaskRepo.update(
                    current.copy(
                        date = newDate,
                        day = DateUtil.weekdayIdx(newCal),
                        postponedCount = current.postponedCount + 1
                    )
                )
                editingIndex = -1
            },
            onMoveGeneral = {
                TaskRepo.update(current.copy(day = -1, date = -1))
                editingIndex = -1
            },
            onDelete = {
                TaskRepo.delete(current.id)
                editingIndex = -1
            },
            onDismiss = { editingIndex = -1 }
        )
    }

    if (showAlertSettings) {
        FullScreenOverlay(onDismiss = { showAlertSettings = false }) {
            TaskAlertSettingsScreen(onBack = { showAlertSettings = false })
        }
    }
}

@Composable
private fun FullScreenOverlay(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
 fun TaskDialog(
    task: PlannerTask,
    isNew: Boolean,
    onSave: (PlannerTask) -> Unit,
    onStart: (String) -> Unit,
    onPostpone: () -> Unit,
    onMoveGeneral: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(task.title) }
    var time by remember { mutableStateOf(task.time) }
    var points by remember { mutableStateOf(task.points.toString()) }
    var priority by remember { mutableStateOf(task.priority) }
    var done by remember { mutableStateOf(task.done) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var remind by remember { mutableStateOf(task.remindMinutes) }
    var alertsOn by remember { mutableStateOf(task.alertsEnabled) }
    var placeLat by remember { mutableStateOf(task.lat) }
    var placeLng by remember { mutableStateOf(task.lng) }
    var placeName by remember { mutableStateOf(task.placeName) }
    var radius by remember { mutableStateOf(task.radiusMeters) }
    var showPlacePicker by remember { mutableStateOf(false) }
    var steps by remember { mutableStateOf(task.subtasks) }
    var newStep by remember { mutableStateOf("") }
    // Day the task lands on: an epoch day, or -1 for General (no date)
    val todayEpoch = DateUtil.epochDay(java.util.Calendar.getInstance())
    var taskDay by remember { mutableStateOf(task.day) }
    // The day the screen was opened on: planner's selected day, or the calendar's day
    val anchorDay = remember { task.day }
    val anchorDate = remember { task.date }
    val dayNames = listOf("Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri")
    val anchorName =
        if (anchorDate == todayEpoch) "Today" else dayNames.getOrElse(anchorDay) { "This day" }
    val anchorLabel = if (anchorDate < 0) "" else anchorName + " " +
            DateUtil.toCalendar(anchorDate).get(java.util.Calendar.DAY_OF_MONTH)

    var taskDate by remember { mutableStateOf(task.date) }
    val defaultLead = TaskAlertStore.defaultLead(androidx.compose.ui.platform.LocalContext.current)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) stringResource(R.string.rs_new_task) else stringResource(R.string.rs_edit_task)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.rs_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Text("Day")
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (anchorDate >= 0) {
                        ReminderChip(anchorLabel, taskDay != -1 && taskDate == anchorDate) {
                            taskDate = anchorDate
                            taskDay = anchorDay
                        }
                    }
                    ReminderChip("No date", taskDay == -1) {
                        taskDate = -1L
                        taskDay = -1
                    }
                }
                Text(
                    when {
                        taskDay == -1 -> "No date: it goes to General."
                        taskDate == anchorDate -> "Goes to " + anchorLabel + "."
                        else -> "Goes to " + dayNames.getOrElse(taskDay) { "" }
                    },
                    color = Color.Gray,
                    fontSize = 11.sp
                )

                Spacer(Modifier.height(12.dp))
                Text("Time")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { showTimePicker = true }) {

                    Text(
                            if (time.isEmpty()) stringResource(R.string.rs_set_time) else displayTime(time),
                            color = PlOrange
                        )
                    }
                    if (time.isNotEmpty()) {
                        TextButton(onClick = { time = "" }) {
                            Text(stringResource(R.string.rs_clear), color = Color.Gray)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = points,
                    onValueChange = { points = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text(stringResource(R.string.rs_points)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.rs_priority))
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (p in listOf("High", "Medium", "Low")) {
                        val sel = priority == p
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) PlOrange else PlOrangeLight)
                                .clickable { priority = p }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                priorityLabel(p),
                                color = if (sel) Color.White else PlOrange,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.rs_remind_before), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(
                            if (remind < 0) stringResource(R.string.rs_remind_default_value, defaultLead)
                            else if (remind == 0) "At the task time"
                            else remind.toString() + " min before",
                            color = Color.Gray,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = alertsOn,
                        onCheckedChange = { alertsOn = it },

                        colors = SwitchDefaults.colors(
                            checkedTrackColor = PlOrange,
                            checkedThumbColor = Color.White,
                            uncheckedThumbColor = Color.White
                        )
                    )
                }
                if (alertsOn) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReminderChip(stringResource(R.string.rs_default), remind < 0) { remind = -1 }
                        ReminderChip(stringResource(R.string.rs_on_time), remind == 0) { remind = 0 }
                        ReminderChip("15", remind == 15) { remind = 15 }
                        ReminderChip("30", remind == 30) { remind = 30 }
                        ReminderChip("60", remind == 60) { remind = 60 }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(stringResource(R.string.rs_task_place), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(4.dp))
                if (placeName.isNotBlank() || placeLat != 0.0 || placeLng != 0.0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (placeName.isNotBlank()) placeName else stringResource(R.string.rs_place_set),
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { showPlacePicker = true }) {
                            Text(stringResource(R.string.rs_change), color = PlOrange, fontSize = 12.sp)
                        }
                        TextButton(onClick = {
                            placeLat = 0.0
                            placeLng = 0.0
                            placeName = ""
                        }) {
                            Text(stringResource(R.string.rs_remove), color = Color(0xFFC62828), fontSize = 12.sp)
                        }
                    }
                    Text(
                        stringResource(R.string.rs_place_alert_body, radius),
                        color = Color.Gray,
                        fontSize = 11.sp
                    )
                } else {
                    OutlinedButton(onClick = { showPlacePicker = true }) {
                        Text(stringResource(R.string.rs_set_place), color = PlOrange)
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(stringResource(R.string.rs_task_steps), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(
                    stringResource(R.string.rs_task_steps_hint),
                    color = Color.Gray,
                    fontSize = 11.sp
                )
                for (index in steps.indices) {
                    val step = steps[index]
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = step.done,
                            onCheckedChange = { checked ->
                                val updated = steps.toMutableList()
                                updated[index] = step.copy(
                                    done = checked,
                                    doneAt = if (checked) System.currentTimeMillis() else 0L
                                )
                                steps = updated
                                if (updated.isNotEmpty() && updated.all { it.done }) done = true
                            }
                        )
                        Text(
                            step.title,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                            textDecoration = if (step.done) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (step.done) Color.Gray else Color.Unspecified
                        )
                        Text("+" + step.points, color = PlOrange, fontSize = 11.sp)
                        TextButton(onClick = {
                            steps = steps.filterIndexed { i, _ -> i != index }
                        }) { Text("×", color = Color(0xFFC62828)) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newStep,
                        onValueChange = { newStep = it },
                        label = { Text(stringResource(R.string.rs_new_step)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (newStep.isNotBlank()) {
                                val total = points.toIntOrNull() ?: 10
                                val base = ((if (total > 0) total else 10) / (steps.size + 1)).coerceAtLeast(1)
                                steps = steps + Subtask(title = newStep.trim(), points = base)
                                newStep = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PlOrange),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(stringResource(R.string.rs_add), color = Color.White, fontSize = 12.sp) }
                }

                if (!isNew) {
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { onStart(startTitleFor(steps, title)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PlOrange)
                    ) {
                        Text(
                            stringResource(R.string.rs_start_work_session),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = done, onCheckedChange = { done = it })
                        Text(stringResource(R.string.rs_mark_done))
                    }
                    if (task.day != -1) {
                        TextButton(onClick = onMoveGeneral) {
                            Text(stringResource(R.string.rs_move_back_general), color = PlOrange)
                        }
                    }
                    TextButton(onClick = onPostpone) {
                        Text(stringResource(R.string.rs_postpone_day), color = PlOrange)
                    }
                    TextButton(onClick = { showDeleteConfirm = true }) {
                        Text(stringResource(R.string.rs_delete_task), color = Color(0xFFC62828))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank()) {
                    val stepList = steps
                    val totalPoints = if (stepList.isEmpty()) (points.toIntOrNull() ?: 0)
                    else stepList.sumOf { it.points }
                    val doneAt = when {
                        !done -> 0L
                        task.done -> task.doneAt
                        else -> System.currentTimeMillis()
                    }
                    onSave(
                        task.copy(
                            title = title.trim(),
                            time = time,
                            points = totalPoints,
                            priority = priority,
                            done = done,
                            doneAt = doneAt,
                            subtasks = stepList,
                            remindMinutes = remind,
                            alertsEnabled = alertsOn,
                            lat = placeLat,
                            lng = placeLng,
                            placeName = placeName.trim(),
                            radiusMeters = radius,
                            day = taskDay,
                            date = taskDate
                        )

                    )
                }
            }) { Text(stringResource(R.string.rs_save), color = PlOrange) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.rs_cancel), color = Color.Gray) }
        }
    )

    if (showPlacePicker) {
        FullScreenOverlay(onDismiss = { showPlacePicker = false }) {
            PlacePickerScreen(
                initialLat = placeLat,
                initialLng = placeLng,
                initialName = placeName,
                initialRadius = radius,
                onResult = { lat, lng, name, r ->
                    placeLat = lat
                    placeLng = lng
                    placeName = name
                    radius = r
                    showPlacePicker = false
                },
                onBack = { showPlacePicker = false }
            )
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.rs_delete_task_q)) },
            text = { Text(stringResource(R.string.rs_delete_task_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) { Text(stringResource(R.string.rs_delete), color = Color(0xFFC62828)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.rs_cancel), color = Color.Gray)
                }
            }
        )
    }

    if (showTimePicker) {
        val parts = time.split(":")
        val startHour = parts.getOrNull(0)?.toIntOrNull() ?: 9
        val startMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val pickerState = rememberTimePickerState(
            initialHour = startHour,
            initialMinute = startMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(onClick = {
                    time = String.format(Locale.US, "%02d:%02d", pickerState.hour, pickerState.minute)
                    showTimePicker = false
                }) { Text(stringResource(R.string.rs_ok), color = PlOrange) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.rs_cancel), color = Color.Gray)
                }
            }
        )
    }
}

@Composable
private fun ReminderChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) PlOrange else PlOrangeLight)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            label,
            color = if (selected) Color.White else PlOrange,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PlannerTaskCard(task: PlannerTask, onClick: () -> Unit) {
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
    var subtitle = (if (task.time.isNotEmpty()) displayTime(task.time) + " · " else "") + "+" + task.points + " pts"
    if (task.hasPlace) subtitle = subtitle + " · 📍"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                task.title,
                fontWeight = FontWeight.Bold,
                color = if (task.done) Color.Gray else Color.Unspecified,
                textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None
            )
            Text(if (task.done) "Done · " + subtitle else subtitle, color = Color.Gray, fontSize = 12.sp)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(chipBg)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(priorityLabel(task.priority), color = chipFg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun displayTime(t: String): String {
    if (t.isEmpty()) return ""
    val parts = t.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: return t
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val suffix = if (h < 12) "AM" else "PM"
    val h12 = if (h % 12 == 0) 12 else h % 12
    return String.format(Locale.US, "%d:%02d %s", h12, m, suffix)
}

// If the task is split, the start button moves to the first step not done yet
private fun startTitleFor(steps: List<Subtask>, title: String): String {
    val first = steps.firstOrNull { !it.done } ?: return title
    return title + " · " + first.title
}

// Priority is stored in Firestore as "High" / "Medium" / "Low"; only the label is translated.
@Composable
private fun priorityLabel(priority: String): String = when (priority) {
    "High" -> stringResource(R.string.rs_high)
    "Medium" -> stringResource(R.string.rs_medium)
    "Low" -> stringResource(R.string.rs_low)
    else -> priority
}
