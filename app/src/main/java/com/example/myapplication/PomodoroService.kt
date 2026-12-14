package com.example.myapplication

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

// This service does two things: keeps the app alive in the background, and shows the timer notification.
// All the logic lives in PomodoroEngine so the screen and the service stay on the same state.
class PomodoroService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        PomodoroEngine.attach(this)
        PomodoroNotifications.ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        PomodoroEngine.attach(this)
        PomodoroNotifications.ensureChannels(this)

        when (intent?.action) {
            ACTION_PAUSE -> PomodoroEngine.pause()
            ACTION_RESUME -> PomodoroEngine.resume()
            ACTION_STOP -> {
                PomodoroEngine.stop()
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
            else -> startForeground(
                PomodoroNotifications.ONGOING_ID,
                PomodoroNotifications.buildOngoing(this, PomodoroEngine.state.value)
            )
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopForegroundCompat()
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    private fun stopForegroundCompat() {
        stopForeground(true)
    }

    companion object {
        const val ACTION_START = "com.example.myapplication.pomodoro.START"
        const val ACTION_PAUSE = "com.example.myapplication.pomodoro.PAUSE"
        const val ACTION_RESUME = "com.example.myapplication.pomodoro.RESUME"
        const val ACTION_STOP = "com.example.myapplication.pomodoro.STOP"

        fun intent(context: Context, action: String): Intent =
            Intent(context, PomodoroService::class.java).setAction(action)

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, intent(context, ACTION_START))
        }
    }
}

// Everything notification related
object PomodoroNotifications {

    const val CHANNEL_ONGOING = "pomodoro_ongoing"
    const val CHANNEL_ALERTS = "pomodoro_alerts"
    const val ONGOING_ID = 7001
    private const val ALERT_ID = 7002
    private const val PERMISSION_POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val ongoing = NotificationChannel(
            CHANNEL_ONGOING,
            Lang.str(context, R.string.rs_ch_timer_running),
            NotificationManager.IMPORTANCE_LOW
        )
        ongoing.description = Lang.str(context, R.string.rs_ch_timer_running_desc)
        ongoing.setShowBadge(false)

        val alerts = NotificationChannel(
            CHANNEL_ALERTS,
            Lang.str(context, R.string.rs_ch_time_up),
            NotificationManager.IMPORTANCE_HIGH
        )
        alerts.description = Lang.str(context, R.string.rs_ch_time_up_desc)
        alerts.enableVibration(true)

        manager.createNotificationChannel(ongoing)
        manager.createNotificationChannel(alerts)
    }

    fun buildOngoing(context: Context, state: PomodoroState): Notification {
        val toggleAction = if (state.running) PomodoroService.ACTION_PAUSE else PomodoroService.ACTION_RESUME
        val toggleLabel = if (state.running) Lang.str(context, R.string.rs_pause)
            else Lang.str(context, R.string.rs_resume)

        val title = if (state.phase == PomodoroPhase.Break) Lang.str(context, R.string.rs_timer_break)
            else Lang.str(context, R.string.rs_work_time)
        val text = pomodoroClock(state.remainingMs) +
            if (state.taskTitle.isNotBlank()) " · " + state.taskTitle else ""

        return NotificationCompat.Builder(context, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_stat_pomodoro)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openAppIntent(context))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, toggleLabel, serviceIntent(context, 1, toggleAction))
            .addAction(0, Lang.str(context, R.string.rs_notif_end), serviceIntent(context, 2, PomodoroService.ACTION_STOP))
            .build()
    }

    fun showOngoing(context: Context, state: PomodoroState) {
        if (!state.active) return
        if (!canPost(context)) return
        ensureChannels(context)
        NotificationManagerCompat.from(context).notify(ONGOING_ID, buildOngoing(context, state))
    }

    fun cancelOngoing(context: Context) {
        NotificationManagerCompat.from(context).cancel(ONGOING_ID)
    }

    // The notification that wakes the user when the time ends
    fun notifyPhaseEnd(context: Context, workFinished: Boolean, state: PomodoroState) {
        if (!canPost(context)) return
        ensureChannels(context)

        val title = if (workFinished) Lang.str(context, R.string.rs_notif_work_over)
            else Lang.str(context, R.string.rs_notif_break_over)
        val text = if (workFinished) {
            Lang.str(context, R.string.rs_notif_take_break, state.breakMinutes)
        } else {
            Lang.str(context, R.string.rs_notif_back_to_work, state.workMinutes)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_pomodoro)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        NotificationManagerCompat.from(context).notify(ALERT_ID, notification)
    }

    private fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 33) return true
        return ContextCompat.checkSelfPermission(
            context,
            PERMISSION_POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun serviceIntent(context: Context, requestCode: Int, action: String): PendingIntent =
        PendingIntent.getService(
            context,
            requestCode,
            PomodoroService.intent(context, action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}
