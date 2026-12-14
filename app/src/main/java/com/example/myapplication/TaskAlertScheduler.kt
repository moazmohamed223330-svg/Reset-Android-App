package com.example.myapplication


import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import java.util.Calendar

// Owns all scheduling: the pre-task alarm, the daily morning alarm, and the geofences
object TaskAlertScheduler {

    // Called after any change in tasks or settings
    fun syncAll(context: Context, tasks: List<PlannerTask>) {
        TaskAlertStore.saveCache(context, tasks)
        rescheduleTasks(context, tasks)
        scheduleDaily(context)
        GeofenceManager.sync(context, tasks)
    }

    // Reschedule every task alarm from scratch
    fun rescheduleTasks(context: Context, tasks: List<PlannerTask>) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        for (id in TaskAlertStore.loadScheduledIds(context)) {
            val old = taskPendingIntent(context, id)
            manager.cancel(old)
            old.cancel()
        }

        val scheduled = mutableListOf<String>()
        val now = System.currentTimeMillis()

        for (task in tasks) {
            if (!task.alertsEnabled || task.done || task.id.isEmpty()) continue

            val taskAt = taskTimeAt(context, task) ?: continue
            val trigger = triggerAt(context, task) ?: continue

            val fireAt = when {
                // Normal case: the reminder time is still ahead
                trigger > now -> trigger
                // The task itself is still coming, but the lead pushed the
                // reminder time into the past: remind right away instead of
                // silently dropping the task (this is the "added a task two
                // minutes ahead and got nothing" case)
                taskAt > now -> now + 3_000L
                // The task time already passed: nothing to remind about
                else -> continue
            }

            schedule(manager, fireAt, taskPendingIntent(context, task.id))
            scheduled.add(task.id)
        }

        TaskAlertStore.saveScheduledIds(context, scheduled)
    }

    // The task's own time (without the lead), in milliseconds
    fun taskTimeAt(context: Context, task: PlannerTask): Long? {
        if (task.date < 0 || task.time.isEmpty()) return null
        val parts = task.time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

        val cal = DateUtil.toCalendar(task.date)
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    // Reminder time = task time minus the lead
    fun triggerAt(context: Context, task: PlannerTask): Long? {
        val taskAt = taskTimeAt(context, task) ?: return null
        val lead = TaskAlertStore.leadFor(context, task)
        return taskAt - lead * 60_000L
    }

    // The daily morning notification
    fun scheduleDaily(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = dailyPendingIntent(context)
        manager.cancel(pending)

        if (!TaskAlertStore.dailyEnabled(context)) return

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, TaskAlertStore.dailyHour(context))
            set(Calendar.MINUTE, TaskAlertStore.dailyMinute(context))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_MONTH, 1)
        }
        manager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pending
        )
    }

    // Called after a phone restart: reschedule from the cache without going online
    fun rescheduleFromCache(context: Context) {
        val tasks = TaskAlertStore.loadCache(context)
        rescheduleTasks(context, tasks)
        scheduleDaily(context)
        GeofenceManager.sync(context, tasks)
    }

    // Does the app have the "Alarms & reminders" permission?
    fun canUseExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return manager.canScheduleExactAlarms()
    }

    // Opens the system screen where the user turns "Alarms & reminders" on
    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT < 31) return
        try {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                .setData(Uri.parse("package:" + context.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            // Some phones do not expose this screen
        }
    }

    private fun schedule(manager: AlarmManager, at: Long, pending: PendingIntent) {
        if (canUseExactAlarms(manager)) {
            if (Build.VERSION.SDK_INT >= 21) {
                // The most reliable kind of alarm: Doze does not postpone it
                manager.setAlarmClock(AlarmManager.AlarmClockInfo(at, pending), pending)
            } else {
                @Suppress("DEPRECATION")
                manager.setExact(AlarmManager.RTC_WAKEUP, at, pending)
            }
        } else {
            // No exact alarm permission: the system decides when it really fires
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }

    private fun canUseExactAlarms(manager: AlarmManager): Boolean {
        return Build.VERSION.SDK_INT < 31 || manager.canScheduleExactAlarms()
    }

    private fun taskPendingIntent(context: Context, taskId: String): PendingIntent {
        val intent = Intent(context, TaskAlertReceiver::class.java)
            .setAction(TaskAlertReceiver.ACTION_TASK)
            .setData(Uri.parse("reset://task/" + taskId))
            .putExtra(TaskAlertReceiver.EXTRA_TASK_ID, taskId)
        return PendingIntent.getBroadcast(
            context,
            taskId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun dailyPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, TaskAlertReceiver::class.java)
            .setAction(TaskAlertReceiver.ACTION_DAILY)
            .setData(Uri.parse("reset://daily"))
        return PendingIntent.getBroadcast(
            context,
            8800,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
