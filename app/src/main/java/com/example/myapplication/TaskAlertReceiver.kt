package com.example.myapplication

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

// Receives the task alarm and the morning summary alarm
class TaskAlertReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_DAILY -> {
                val tasks = TaskAlertStore.loadCache(context)
                TaskNotifications.showDailySummary(context, tasks)
            }
            else -> {
                val id = intent.getStringExtra(EXTRA_TASK_ID) ?: return
                val task = TaskAlertStore.loadCache(context).firstOrNull { it.id == id } ?: return
                if (!task.alertsEnabled || task.done) return
                TaskNotifications.showTaskReminder(context, task)
            }
        }
    }

    companion object {
        const val ACTION_TASK = "com.example.myapplication.alerts.TASK"
        const val ACTION_DAILY = "com.example.myapplication.alerts.DAILY"
        const val EXTRA_TASK_ID = "task_id"
    }
}
