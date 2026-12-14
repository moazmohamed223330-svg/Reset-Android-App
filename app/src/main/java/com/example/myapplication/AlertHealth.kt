package com.example.myapplication

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

private val HealthOrange = Color(0xFFD9480F)
private val HealthGreen = Color(0xFF2F9E44)
private val HealthRed = Color(0xFFE03131)
private const val HEALTH_CHANNEL = "task_reminders"

object AlertHealth {

    fun notificationsAllowed(context: Context): Boolean = TaskNotifications.canPost(context)

    fun exactAlarmsAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return manager.canScheduleExactAlarms()
    }

    fun batteryRestricted(context: Context): Boolean {
        val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return !power.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun scheduledCount(context: Context): Int = TaskAlertStore.loadScheduledIds(context).size

    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= 26) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(Uri.parse("package:" + context.packageName))
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT < 31) return
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
            .setData(Uri.parse("package:" + context.packageName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openBatterySettings(context: Context) {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun sendTestNotification(context: Context) {
        TaskNotifications.ensureChannels(context)
        if (!notificationsAllowed(context)) return
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, HEALTH_CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_task)
            .setContentTitle("تجربة إشعار")
            .setContentText("لو وصلت دي، يبقى الإشعارات والصلاحية تمام")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(open)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(9001, notification)
        } catch (e: SecurityException) {
        }
    }
}

@Composable
private fun HealthRow(label: String, ok: Boolean, onFix: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(50))
                .background(if (ok) HealthGreen else HealthRed)
        )
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 13.sp, modifier = Modifier.weight(1f))
        if (ok) {
            Text("تمام", fontSize = 12.sp, color = HealthGreen)
        } else {
            TextButton(onClick = onFix) {
                Text("صلّح", color = HealthOrange, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun AlertHealthCard() {
    val context = LocalContext.current
    var refresh by remember { mutableStateOf(0) }

    val notifications = remember(refresh) { AlertHealth.notificationsAllowed(context) }
    val exact = remember(refresh) { AlertHealth.exactAlarmsAllowed(context) }
    val battery = remember(refresh) { AlertHealth.batteryRestricted(context) }
    val scheduled = remember(refresh) { AlertHealth.scheduledCount(context) }

    Surface(
        color = AppColors.card,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("حالة الإشعارات", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(8.dp))

            HealthRow("صلاحية الإشعارات", notifications) {
                AlertHealth.openNotificationSettings(context)
            }
            HealthRow("المنبه الدقيق (Exact alarm)", exact) {
                AlertHealth.openExactAlarmSettings(context)
            }
            HealthRow("البطارية مش مقيّدة", !battery) {
                AlertHealth.openBatterySettings(context)
            }

            Spacer(Modifier.height(6.dp))
            Text("مهام عندها منبه دلوقتي: $scheduled", fontSize = 12.sp, color = Color.Gray)

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { AlertHealth.sendTestNotification(context) },
                    colors = ButtonDefaults.buttonColors(containerColor = HealthOrange)
                ) {
                    Text("جرّب إشعار")
                }
                OutlinedButton(onClick = {
                    `TaskAlertScheduler`.syncAll(context, TaskAlertStore.loadCache(context))
                    refresh++
                }) {
                    Text("أعد الجدولة", color = HealthOrange)
                }
            }
            TextButton(onClick = { refresh++ }) {
                Text("تحديث الحالة", color = HealthOrange, fontSize = 12.sp)
            }
        }
    }
}
