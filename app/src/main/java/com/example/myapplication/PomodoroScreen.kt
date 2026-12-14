package com.example.myapplication

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

private val PmOrange = Color(0xFFD9480F)
private const val PM_PERMISSION = "android.permission.POST_NOTIFICATIONS"

@Composable
fun PomodoroScreen(taskTitle: String = "", onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val state by PomodoroEngine.state.collectAsState()

    var canPost by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, PM_PERMISSION) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> canPost = granted }

    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Text(stringResource(R.string.rs_back), color = PmOrange)
            }
            Spacer(Modifier.weight(1f))
            Text(stringResource(R.string.rs_pomodoro_title), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        if (taskTitle.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.rs_working_on, taskTitle),
                color = Color.Gray,
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(18.dp))

        // Countdown ring
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(230.dp)) {
                val strokeWidth = 16.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)

                drawArc(
                    color = AppColors.orangeTint,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = PmOrange,
                    startAngle = -90f,
                    sweepAngle = 360f * state.progress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    pomodoroClock(state.remainingMs),
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(phaseLabel(state), color = Color.Gray, fontSize = 14.sp)
                if (state.completedSessions > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.rs_finished_sessions, state.completedSessions),
                        color = PmOrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (state.phase == PomodoroPhase.Idle) {
            Button(
                onClick = {
                    if (!canPost) permissionLauncher.launch(PM_PERMISSION)
                    PomodoroEngine.start(taskTitle)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PmOrange)
            ) {
                Text(stringResource(R.string.rs_start), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (state.running) PomodoroEngine.pause() else PomodoroEngine.resume()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PmOrange)
                ) {
                    Text(
                        if (state.running) stringResource(R.string.rs_pause)
                        else stringResource(R.string.rs_resume),
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                OutlinedButton(
                    onClick = { PomodoroEngine.resetPhase() },
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(stringResource(R.string.rs_reset), fontWeight = FontWeight.Bold, color = PmOrange)
                }
            }
            TextButton(
                onClick = {
                    PomodoroEngine.stop()
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.rs_end_session), color = Color.Gray)
            }
        }

        if (!canPost) {
            Spacer(Modifier.height(10.dp))
            Surface(
                color = AppColors.orangeTint,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.rs_enable_notifications),
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { permissionLauncher.launch(PM_PERMISSION) }) {
                        Text(stringResource(R.string.rs_turn_on), color = PmOrange, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        // Duration settings
        Surface(
            color = AppColors.card,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.rs_work_time), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (preset in listOf(15, 25, 45, 50)) {
                        PresetChip(
                            text = stringResource(R.string.rs_minutes_short, preset),
                            selected = state.workMinutes == preset,
                            onClick = { PomodoroEngine.setWorkMinutes(preset) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                MinuteStepper(
                    value = state.workMinutes,
                    unit = stringResource(R.string.rs_minutes_unit),
                    onMinus = { PomodoroEngine.setWorkMinutes(state.workMinutes - 5) },
                    onPlus = { PomodoroEngine.setWorkMinutes(state.workMinutes + 5) }
                )

                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color(0xFFE0E0E0))
                )
                Spacer(Modifier.height(16.dp))

                Text(stringResource(R.string.rs_break_time), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (preset in listOf(5, 10, 15)) {
                        PresetChip(
                            text = stringResource(R.string.rs_minutes_short, preset),
                            selected = state.breakMinutes == preset,
                            onClick = { PomodoroEngine.setBreakMinutes(preset) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                MinuteStepper(
                    value = state.breakMinutes,
                    unit = stringResource(R.string.rs_minutes_unit),
                    onMinus = { PomodoroEngine.setBreakMinutes(state.breakMinutes - 1) },
                    onPlus = { PomodoroEngine.setBreakMinutes(state.breakMinutes + 1) }
                )

                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.rs_durations_note),
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.rs_timer_runs_note),
            color = Color.Gray,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(30.dp))
    }
}

@Composable
private fun PresetChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) PmOrange else AppColors.orangeTint)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text,
            color = if (selected) Color.White else PmOrange,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun MinuteStepper(
    value: Int,
    unit: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = onMinus,
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.size(36.dp)
        ) {
            Text("−", fontSize = 18.sp, color = PmOrange)
        }
        Text(
            value.toString() + " " + unit,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 90.dp)
        )
        OutlinedButton(
            onClick = onPlus,
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.size(36.dp)
        ) {
            Text("+", fontSize = 18.sp, color = PmOrange)
        }
    }
}

@Composable
private fun phaseLabel(state: PomodoroState): String {
    if (state.phase == PomodoroPhase.Idle) return stringResource(R.string.rs_ready_to_start)
    val name = if (state.phase == PomodoroPhase.Work) stringResource(R.string.rs_work_time)
    else stringResource(R.string.rs_break_time)
    return if (state.running) name else name + stringResource(R.string.rs_paused_suffix)
}
