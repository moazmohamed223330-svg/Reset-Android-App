package com.example.myapplication

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

// After a phone restart or an app update the alarms are lost, so we reschedule them
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            TaskNotifications.ensureChannels(context)
            `TaskAlertScheduler`.rescheduleFromCache(context)
        }
    }
}
