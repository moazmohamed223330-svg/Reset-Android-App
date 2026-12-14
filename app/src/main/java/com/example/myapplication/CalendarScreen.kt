package com.example.myapplication

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import java.util.Calendar

private val OrangeCal = Color(0xFFD9480F)
@Composable
private fun monthName(index: Int): String = stringResource(
    when (index) {
        0 -> R.string.rs_m01
        1 -> R.string.rs_m02
        2 -> R.string.rs_m03
        3 -> R.string.rs_m04
        4 -> R.string.rs_m05
        5 -> R.string.rs_m06
        6 -> R.string.rs_m07
        7 -> R.string.rs_m08
        8 -> R.string.rs_m09
        9 -> R.string.rs_m10
        10 -> R.string.rs_m11
        else -> R.string.rs_m12
    }
)

@Composable
private fun weekHeaders(): List<String> = listOf(
    stringResource(R.string.rs_wd_sat),
    stringResource(R.string.rs_wd_sun),
    stringResource(R.string.rs_wd_mon),
    stringResource(R.string.rs_wd_tue),
    stringResource(R.string.rs_wd_wed),
    stringResource(R.string.rs_wd_thu),
    stringResource(R.string.rs_wd_fri)
)

private fun weekdayIdx(c: Calendar): Int = c.get(Calendar.DAY_OF_WEEK) % 7

private fun sameDay(a: Calendar, b: Calendar): Boolean =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
private fun taskOnDate(t: PlannerTask, cal: Calendar): Boolean {
    return if (t.date >= 0) t.date == DateUtil.epochDay(cal)
    else sameDay(cal, Calendar.getInstance()) && t.day == weekdayIdx(cal)
}
@Composable


fun CalendarScreen(onStartPomodoro: (String) -> Unit = {}) {
    var tasks by remember { mutableStateOf(listOf<PlannerTask>()) }
    DisposableEffect(Unit) {
        val registration = TaskRepo.listen { list -> tasks = list }
        onDispose { registration?.remove() }
    }

    val today = Calendar.getInstance()
    var year by remember { mutableStateOf(today.get(Calendar.YEAR)) }
    var month by remember { mutableStateOf(today.get(Calendar.MONTH)) }
    var selected by remember { mutableStateOf(today.clone() as Calendar) }
    var showNewTask by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<PlannerTask?>(null) }

    val first = Calendar.getInstance().apply { clear(); set(year, month, 1) }
    val offset = weekdayIdx(first)
    val daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cells = offset + daysInMonth
    val rows = (cells + 6) / 7

    val selectedTasks = tasks
        .filter { !taskHasPlace(it) && taskOnDate(it, selected) }
        .sortedBy { it.time }


    Box(modifier = Modifier.fillMaxSize().background(AppColors.calBg)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp)
        ) {
            Text(stringResource(R.string.rs_calendar_title), fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = {
                    if (month == 0) { month = 11; year -= 1 } else month -= 1
                }) { Text("<", fontSize = 22.sp, color = OrangeCal) }
                Text(monthName(month) + " " + year, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = {
                    if (month == 11) { month = 0; year += 1 } else month += 1
                }) { Text(">", fontSize = 22.sp, color = OrangeCal) }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                weekHeaders().forEach {
                    Text(
                        it,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            for (r in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val dayNum = r * 7 + col - offset + 1
                        if (dayNum < 1 || dayNum > daysInMonth) {
                            Box(modifier = Modifier.weight(1f).height(46.dp))
                        } else {
                            val cal = Calendar.getInstance().apply { clear(); set(year, month, dayNum) }
                            val isSelected = sameDay(cal, selected)
                            val isToday = sameDay(cal, today)
                            val hasTasks = tasks.any { !taskHasPlace(it) && taskOnDate(it, cal) }

                            Box(
                                modifier = Modifier.weight(1f).height(46.dp).padding(2.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> OrangeCal
                                            isToday ->  AppColors.orangeTint
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable { selected = cal },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        dayNum.toString(),
                                        fontSize = 15.sp,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                    )
                                    if (hasTasks) {
                                        Box(
                                            modifier = Modifier.padding(top = 2.dp).size(5.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else OrangeCal)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                selected.get(Calendar.DAY_OF_MONTH).toString() + " " + monthName(selected.get(Calendar.MONTH)),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))

            if (selectedTasks.isEmpty()) {
                Text(stringResource(R.string.rs_no_tasks_day), color = Color.Gray)
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 90.dp)) {
                    items(selectedTasks) { t ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { editingTask = t },
                            colors = CardDefaults.cardColors(containerColor = AppColors.card)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t.title, fontWeight = FontWeight.Medium)
                                    Text(stringResource(R.string.rs_task_meta, t.time, t.points), color = Color.Gray, fontSize = 12.sp)
                                }
                                if (t.done) Text(stringResource(R.string.rs_done), color = OrangeCal, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showNewTask = true },
            containerColor = OrangeCal,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.rs_add_task))
        }
    }

    val editing = editingTask
    if (showNewTask || editing != null) {
        val current = editing ?: PlannerTask(
            title = "",
            time = "",
            priority = "Medium",
            points = 5,
            day = DateUtil.weekdayIdx(selected),
            date = DateUtil.epochDay(selected)
        )
        TaskDialog(
            task = current,
            isNew = editing == null,
            onSave = { updated ->
                if (editing == null) TaskRepo.add(updated) else TaskRepo.update(updated)
                showNewTask = false
                editingTask = null
            },
            onStart = { startTitle ->
                showNewTask = false
                editingTask = null
                onStartPomodoro(startTitle)
            },
            onPostpone = {
                val newDate = if (current.date >= 0) current.date + 1
                else DateUtil.epochDay(selected) + 1
                val newCal = DateUtil.toCalendar(newDate)
                TaskRepo.update(
                    current.copy(
                        date = newDate,
                        day = DateUtil.weekdayIdx(newCal),
                        postponedCount = current.postponedCount + 1
                    )
                )
                editingTask = null
            },
            onMoveGeneral = {
                TaskRepo.update(current.copy(day = -1, date = -1))
                editingTask = null
            },
            onDelete = {
                TaskRepo.delete(current.id)
                editingTask = null
            },
            onDismiss = {
                showNewTask = false
                editingTask = null
            }
        )
    }
}
