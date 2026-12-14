package com.example.myapplication

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

// Keeps a short history of every notification the app showed,
// so the bell screen has something to list.
object NotificationStore {

    private const val PREFS = "reset_notification_log"
    private const val KEY_ITEMS = "items"
    private const val MAX_ITEMS = 200

    data class Item(
        val at: Long,
        val title: String,
        val body: String,
        val kind: String
    )

    // Newest first
    fun all(context: Context): List<Item> = load(context)

    fun count(context: Context): Int = load(context).size

    fun add(context: Context, title: String, body: String, kind: String) {
        if (title.isBlank() && body.isBlank()) return
        val items = load(context).toMutableList()
        items.add(0, Item(System.currentTimeMillis(), title, body, kind))
        save(context, items.take(MAX_ITEMS))
    }

    fun clear(context: Context) {
        prefs(context).edit().remove(KEY_ITEMS).apply()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun load(context: Context): List<Item> {
        val raw = prefs(context).getString(KEY_ITEMS, null) ?: return emptyList()
        val result = mutableListOf<Item>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                result.add(
                    Item(
                        at = o.optLong("at", 0L),
                        title = o.optString("title", ""),
                        body = o.optString("body", ""),
                        kind = o.optString("kind", "task")
                    )
                )
            }
        } catch (e: Exception) {
            return emptyList()
        }
        return result
    }

    private fun save(context: Context, items: List<Item>) {
        val array = JSONArray()
        for (item in items) {
            val o = JSONObject()
            o.put("at", item.at)
            o.put("title", item.title)
            o.put("body", item.body)
            o.put("kind", item.kind)
            array.put(o)
        }
        prefs(context).edit().putString(KEY_ITEMS, array.toString()).apply()
    }
}
