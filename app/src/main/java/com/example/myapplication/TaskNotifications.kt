package com.example.myapplication

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.util.Calendar

// Task notifications: reminder before a task, morning summary, and place alert
object TaskNotifications {

    const val CHANNEL_REMINDERS = "task_reminders"
    const val CHANNEL_DAILY = "task_daily"
    const val CHANNEL_PLACE = "task_place"

    private const val DAILY_ID = 8101
    private const val PERMISSION_POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            Lang.str(context, R.string.rs_ch_task_reminders),
            NotificationManager.IMPORTANCE_HIGH
        )
        reminders.description = Lang.str(context, R.string.rs_ch_task_reminders_desc)

        val daily = NotificationChannel(
            CHANNEL_DAILY,
            Lang.str(context, R.string.rs_ch_today_summary),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        daily.description = Lang.str(context, R.string.rs_ch_today_summary_desc)

        val place = NotificationChannel(
            CHANNEL_PLACE,
            Lang.str(context, R.string.rs_ch_place),
            NotificationManager.IMPORTANCE_HIGH
        )
        place.description = Lang.str(context, R.string.rs_ch_place_desc)

        manager.createNotificationChannel(reminders)
        manager.createNotificationChannel(daily)
        manager.createNotificationChannel(place)
    }

    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 33) return true
        return ContextCompat.checkSelfPermission(
            context,
            PERMISSION_POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    // Reminder before a task
    fun showTaskReminder(context: Context, task: PlannerTask) {
        if (!canPost(context)) return
        ensureChannels(context)

        val lead = TaskAlertStore.leadFor(context, task)
        val whenText = if (task.time.isNotEmpty())
            Lang.str(context, R.string.rs_at_time, taskTimeLabel(task.time))
        else Lang.str(context, R.string.rs_now)
        val leadText = if (lead > 0) Lang.str(context, R.string.rs_notif_in_min, lead)
        else Lang.str(context, R.string.rs_time_is_now)
        var body = whenText + " · " + leadText
        if (task.placeName.isNotBlank())
            body = body + Lang.str(context, R.string.rs_notif_place_line, task.placeName)

        NotificationStore.add(context, task.title, body, "task")

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_task)
            .setContentTitle(task.title)
            .setContentText(whenText + " · " + leadText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openApp(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        notifySafely(context, reminderId(task.id), notification)
    }

    // Morning summary
    fun showDailySummary(context: Context, tasks: List<PlannerTask>) {
        if (!canPost(context)) return
        ensureChannels(context)

        val today = todayTasks(tasks)
        if (today.isEmpty()) return

        val names = today.take(3).joinToString(", ") { it.title }
        val more = if (today.size > 3) Lang.str(context, R.string.rs_notif_and_more, today.size - 3) else ""
        val body = names + more
        val title = Lang.str(context, R.string.rs_notif_today_count, today.size)

        NotificationStore.add(context, title, body, "daily")

        val notification = NotificationCompat.Builder(context, CHANNEL_DAILY)
            .setSmallIcon(R.drawable.ic_stat_task)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openApp(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notifySafely(context, DAILY_ID, notification)
    }

    // When you arrive at the task place
    fun showPlaceAlert(context: Context, task: PlannerTask) {
        if (!canPost(context)) return
        ensureChannels(context)

        val place = if (task.placeName.isNotBlank()) task.placeName
        else Lang.str(context, R.string.rs_notif_place_you_set)
        val body = if (task.time.isNotEmpty())
            Lang.str(context, R.string.rs_notif_you_are_at, place) + Lang.str(context, R.string.rs_notif_task_at, taskTimeLabel(task.time))
        else
            Lang.str(context, R.string.rs_notif_you_are_at, place)

        NotificationStore.add(context, task.title, body, "place")

        val notification = NotificationCompat.Builder(context, CHANNEL_PLACE)
            .setSmallIcon(R.drawable.ic_stat_task)
            .setContentTitle(task.title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openApp(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        notifySafely(context, reminderId(task.id) + 1, notification)
    }

    // Today tasks: dated today, or old tasks whose weekday is today
    fun todayTasks(tasks: List<PlannerTask>): List<PlannerTask> {
        val today = DateUtil.epochDay(Calendar.getInstance())
        val weekday = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) % 7
        return tasks
            .filter { !it.done && it.alertsEnabled }
            .filter { if (it.date >= 0) it.date == today else it.day == weekday }
            .sortedBy { it.time }
    }

    private fun reminderId(taskId: String): Int = 8200 + (taskId.hashCode() and 0xFFFF)

    private fun notifySafely(context: Context, id: Int, notification: Notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (e: SecurityException) {
            // The permission was revoked in system settings; we do not crash
        }
    }

    private fun openApp(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
