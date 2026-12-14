package com.example.myapplication

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

private val WrOrange = Color(0xFFD9480F)
@Composable
private fun weekDayName(index: Int): String = stringResource(
    when (index) {
        0 -> R.string.rs_wd_sat
        1 -> R.string.rs_wd_sun
        2 -> R.string.rs_wd_mon
        3 -> R.string.rs_wd_tue
        4 -> R.string.rs_wd_wed
        5 -> R.string.rs_wd_thu
        else -> R.string.rs_wd_fri
    }
)

@Composable
fun WeeklyReportScreen(onBack: () -> Unit) {
    val tasks = remember { mutableStateListOf<PlannerTask>() }

    DisposableEffect(Unit) {
        val registration = TaskRepo.listen { list ->
            tasks.clear()
            tasks.addAll(list)
        }
        onDispose { registration?.remove() }
    }

    val lastWeek = TaskStats.weekPoints(tasks, -1)
    val lastWeekTotal = lastWeek.sumOf { it.second }
    val best = lastWeek.maxByOrNull { it.second }
    val mostPostponed = TaskStats.mostPostponed(tasks)
    val nextWeek = TaskStats.tasksInWeek(tasks, 1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.rs_back), color = WrOrange) }
            Spacer(Modifier.weight(1f))
            Text(stringResource(R.string.rs_report_title), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(16.dp))

        // Last week
        Surface(
            color = AppColors.card,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.rs_report_last_week), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.rs_report_points_per_day), color = Color.Gray, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))

                val maxPoints = (lastWeek.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)

                for (i in lastWeek.indices) {
                    val day = lastWeek[i].first
                    val points = lastWeek[i].second
                    val cal = DateUtil.toCalendar(day)
                    val dayIndex = cal.get(Calendar.DAY_OF_WEEK) % 7

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            weekDayName(dayIndex),
                            fontSize = 12.sp,
                            modifier = Modifier.width(64.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(AppColors.orangeTint)
                        ) {
                            if (points > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(points.toFloat() / maxPoints.toFloat())
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(50))
                                        .background(WrOrange)
                                )
                            }
                        }
                        Text(
                            points.toString(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (points > 0) WrOrange else Color.Gray,
                            modifier = Modifier.width(36.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.rs_report_week_total), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(stringResource(R.string.rs_report_total_points, lastWeekTotal), fontWeight = FontWeight.Bold, color = WrOrange)
                }
                if (best != null && best.second > 0) {
                    val bestDay = DateUtil.toCalendar(best.first).get(Calendar.DAY_OF_WEEK) % 7
                    Text(
                        stringResource(R.string.rs_report_best_day, weekDayName(bestDay), best.second),
                        color = Color.Gray,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Most postponed task
        Surface(
            color = AppColors.card,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.rs_report_most_postponed), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                if (mostPostponed == null) {
                    Text(stringResource(R.string.rs_report_no_postpone), color = Color.Gray, fontSize = 13.sp)
                } else {
                    Text(mostPostponed.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        stringResource(R.string.rs_report_postponed_times, mostPostponed.postponedCount),
                        color = Color(0xFFC62828),
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Next week at a glance
        Surface(
            color = AppColors.card,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.rs_report_next_week), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.rs_report_next_week_sub), color = Color.Gray, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))

                if (nextWeek.isEmpty()) {
                    Text(stringResource(R.string.rs_report_no_next_week), color = Color.Gray, fontSize = 13.sp)
                } else {
                    for (task in nextWeek) {
                        val cal = DateUtil.toCalendar(task.date)
                        val dayIndex = cal.get(Calendar.DAY_OF_WEEK) % 7
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    weekDayName(dayIndex) + " " + cal.get(Calendar.DAY_OF_MONTH) +
                                        if (task.time.isNotEmpty()) " · " + taskTimeLabel(task.time) else "",
                                    color = Color.Gray,
                                    fontSize = 11.sp
                                )
                            }
                            Text(
                                stringResource(R.string.rs_report_pts, TaskStats.totalPoints(task)),
                                color = WrOrange,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(30.dp))
    }
}
