package com.example.myapplication

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

// All task notification settings plus the task cache the notifications read from
// (the cache matters so an alert works with the app closed and without opening Firestore)
object TaskAlertStore {

    private const val PREFS = "reset_alerts"
    private const val KEY_DEFAULT_LEAD = "default_lead_minutes"
    private const val KEY_DAILY_ENABLED = "daily_enabled"
    private const val KEY_DAILY_HOUR = "daily_hour"
    private const val KEY_DAILY_MINUTE = "daily_minute"
    private const val KEY_CACHE = "tasks_cache"
    private const val KEY_SCHEDULED = "scheduled_ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // Default reminder lead in minutes (30 as requested)
    fun defaultLead(context: Context): Int = prefs(context).getInt(KEY_DEFAULT_LEAD, 30)

    fun setDefaultLead(context: Context, minutes: Int) {
        prefs(context).edit().putInt(KEY_DEFAULT_LEAD, minutes.coerceIn(0, 720)).apply()
    }

    // The task actual lead: use its own value when set, otherwise the default
    fun leadFor(context: Context, task: PlannerTask): Int =
        if (task.remindMinutes >= 0) task.remindMinutes else defaultLead(context)

    // Morning notification
    fun dailyEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DAILY_ENABLED, true)

    fun setDailyEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_DAILY_ENABLED, enabled).apply()
    }

    fun dailyHour(context: Context): Int = prefs(context).getInt(KEY_DAILY_HOUR, 8)

    fun dailyMinute(context: Context): Int = prefs(context).getInt(KEY_DAILY_MINUTE, 0)

    fun setDailyTime(context: Context, hour: Int, minute: Int) {
        prefs(context).edit()
            .putInt(KEY_DAILY_HOUR, hour.coerceIn(0, 23))
            .putInt(KEY_DAILY_MINUTE, minute.coerceIn(0, 59))
            .apply()
    }

    // Save a copy of the tasks after any Firestore change
    fun saveCache(context: Context, tasks: List<PlannerTask>) {
        val array = JSONArray()
        for (t in tasks) {
            val o = JSONObject()
            o.put("id", t.id)
            o.put("title", t.title)
            o.put("time", t.time)
            o.put("priority", t.priority)
            o.put("points", t.points)
            o.put("day", t.day)
            o.put("done", t.done)
            o.put("date", t.date)
            o.put("remind", t.remindMinutes)
            o.put("alerts", t.alertsEnabled)
            o.put("lat", t.lat)
            o.put("lng", t.lng)
            o.put("place", t.placeName)
            o.put("radius", t.radiusMeters)
            array.put(o)
        }
        prefs(context).edit().putString(KEY_CACHE, array.toString()).apply()
    }

    fun loadCache(context: Context): List<PlannerTask> {
        val raw = prefs(context).getString(KEY_CACHE, null) ?: return emptyList()
        val result = mutableListOf<PlannerTask>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                result.add(
                    PlannerTask(
                        title = o.optString("title", ""),
                        time = o.optString("time", ""),
                        priority = o.optString("priority", "Medium"),
                        points = o.optInt("points", 0),
                        day = o.optInt("day", -1),
                        done = o.optBoolean("done", false),
                        id = o.optString("id", ""),
                        date = o.optLong("date", -1L),
                        remindMinutes = o.optInt("remind", -1),
                        alertsEnabled = o.optBoolean("alerts", true),
                        lat = o.optDouble("lat", 0.0),
                        lng = o.optDouble("lng", 0.0),
                        placeName = o.optString("place", ""),
                        radiusMeters = o.optInt("radius", 200)
                    )
                )
            }
        } catch (e: Exception) {
            return emptyList()
        }
        return result
    }

    // Tasks that currently have alarms, so we can cancel them before rescheduling
    fun saveScheduledIds(context: Context, ids: List<String>) {
        prefs(context).edit().putString(KEY_SCHEDULED, JSONArray(ids).toString()).apply()
    }

    fun loadScheduledIds(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_SCHEDULED, null) ?: return emptyList()
        val result = mutableListOf<String>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) result.add(array.getString(i))
        } catch (e: Exception) {
            return emptyList()
        }
        return result
    }
}

// "14:30" => "2:30 PM"
fun taskTimeLabel(time: String): String {
    if (time.isEmpty()) return ""
    val parts = time.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: return time
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val suffix = when {
        h < 12 -> if (Lang.isArabic) "ص" else "AM"
        else -> if (Lang.isArabic) "م" else "PM"
    }
    val h12 = if (h % 12 == 0) 12 else h % 12
    return String.format(Locale.US, "%d:%02d %s", h12, m, suffix)
}
