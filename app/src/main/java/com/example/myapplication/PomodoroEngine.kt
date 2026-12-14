package com.example.myapplication

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

// Timer phases
enum class PomodoroPhase { Idle, Work, Break }

// The state the screen and the notification read from
data class PomodoroState(
    val phase: PomodoroPhase = PomodoroPhase.Idle,
    val running: Boolean = false,
    val workMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val remainingMs: Long = 25 * 60_000L,
    val totalMs: Long = 25 * 60_000L,
    val completedSessions: Int = 0,
    val taskTitle: String = ""
) {
    val active: Boolean get() = phase != PomodoroPhase.Idle

    val progress: Float
        get() = if (totalMs <= 0L) 0f else (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
}

// Millis to an mm:ss string
fun pomodoroClock(ms: Long): String {
    val totalSeconds = ((ms + 999L) / 1000L).coerceAtLeast(0L)
    return String.format(Locale.US, "%02d:%02d", totalSeconds / 60L, totalSeconds % 60L)
}

object PomodoroEngine {

    private const val TICK_MS = 500L
    private const val MINUTE_MS = 60_000L

    private val _state = MutableStateFlow(PomodoroState())
    val state: StateFlow<PomodoroState> = _state

    private val handler = Handler(Looper.getMainLooper())
    private var endsAt = 0L
    private var lastNotifiedSecond = -1L
    private var appContext: Context? = null

    private val ticker = object : Runnable {
        override fun run() {
            tick()
            if (_state.value.running) handler.postDelayed(this, TICK_MS)
        }
    }

    fun attach(context: Context) {
        if (appContext == null) appContext = context.applicationContext
    }

    fun setWorkMinutes(minutes: Int) {
        val value = minutes.coerceIn(1, 180)
        val s = _state.value
        _state.value = if (s.phase == PomodoroPhase.Idle) {
            val ms = value * MINUTE_MS
            s.copy(workMinutes = value, remainingMs = ms, totalMs = ms)
        } else {
            s.copy(workMinutes = value)
        }
    }

    fun setBreakMinutes(minutes: Int) {
        _state.value = _state.value.copy(breakMinutes = minutes.coerceIn(1, 60))
    }

    // Start a fresh work session from the beginning
    fun start(taskTitle: String) {
        val s = _state.value
        val ms = s.workMinutes * MINUTE_MS
        endsAt = SystemClock.elapsedRealtime() + ms
        lastNotifiedSecond = -1L
        _state.value = s.copy(
            phase = PomodoroPhase.Work,
            running = true,
            remainingMs = ms,
            totalMs = ms,
            completedSessions = 0,
            taskTitle = taskTitle
        )
        startTicker()
        appContext?.let { PomodoroService.start(it) }
    }

    fun pause() {
        val s = _state.value
        if (!s.running) return
        val left = (endsAt - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        handler.removeCallbacks(ticker)
        _state.value = s.copy(running = false, remainingMs = left)
        refreshNotification()
    }

    fun resume() {
        val s = _state.value
        if (s.running || s.phase == PomodoroPhase.Idle) return
        val left = if (s.remainingMs > 0L) s.remainingMs else s.totalMs
        endsAt = SystemClock.elapsedRealtime() + left
        _state.value = s.copy(running = true, remainingMs = left)
        startTicker()
        refreshNotification()
    }

    // Restart the current phase from the start, paused
    fun resetPhase() {
        val s = _state.value
        if (s.phase == PomodoroPhase.Idle) return
        val full = if (s.phase == PomodoroPhase.Work) s.workMinutes * MINUTE_MS else s.breakMinutes * MINUTE_MS
        handler.removeCallbacks(ticker)
        endsAt = SystemClock.elapsedRealtime() + full
        _state.value = s.copy(running = false, remainingMs = full, totalMs = full)
        refreshNotification()
    }

    // End the whole session
    fun stop() {
        handler.removeCallbacks(ticker)
        val s = _state.value
        val ms = s.workMinutes * MINUTE_MS
        _state.value = PomodoroState(
            workMinutes = s.workMinutes,
            breakMinutes = s.breakMinutes,
            remainingMs = ms,
            totalMs = ms
        )
        appContext?.let { ctx ->
            PomodoroNotifications.cancelOngoing(ctx)
            ctx.stopService(Intent(ctx, PomodoroService::class.java))
        }
    }

    private fun tick() {
        val s = _state.value
        if (!s.running) return
        val left = endsAt - SystemClock.elapsedRealtime()
        if (left <= 0L) {
            advance()
        } else {
            _state.value = s.copy(remainingMs = left)
            val second = left / 1000L
            if (second != lastNotifiedSecond) {
                lastNotifiedSecond = second
                refreshNotification()
            }
        }
    }

    // Work ends => break, break ends => work, all automatic
    private fun advance() {
        val s = _state.value
        val finishedWork = s.phase == PomodoroPhase.Work
        val nextPhase = if (finishedWork) PomodoroPhase.Break else PomodoroPhase.Work
        val nextMs = (if (finishedWork) s.breakMinutes else s.workMinutes) * MINUTE_MS

        endsAt = SystemClock.elapsedRealtime() + nextMs
        lastNotifiedSecond = -1L
        _state.value = s.copy(
            phase = nextPhase,
            running = true,
            remainingMs = nextMs,
            totalMs = nextMs,
            completedSessions = if (finishedWork) s.completedSessions + 1 else s.completedSessions
        )

        val ctx = appContext
        if (ctx != null) {
            PomodoroNotifications.notifyPhaseEnd(ctx, finishedWork, _state.value)
            PomodoroNotifications.showOngoing(ctx, _state.value)
        }
    }

    private fun startTicker() {
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    private fun refreshNotification() {
        val ctx = appContext ?: return
        PomodoroNotifications.showOngoing(ctx, _state.value)
    }
}
