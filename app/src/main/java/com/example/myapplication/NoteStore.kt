package com.example.myapplication

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Note(
    val id: String = "",
    val text: String = "",
    val color: Int = 0,
    val createdAt: Long = 0L
)

// Notes are saved on the phone (SharedPreferences) so they open without internet
object NoteStore {

    private const val PREFS = "reset_notes"
    private const val KEY = "notes"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): List<Note> {
        val raw = prefs(context).getString(KEY, null) ?: return emptyList()
        val result = mutableListOf<Note>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                result.add(
                    Note(
                        id = o.optString("id", ""),
                        text = o.optString("text", ""),
                        color = o.optInt("color", 0),
                        createdAt = o.optLong("created", 0L)
                    )
                )
            }
        } catch (e: Exception) {
            return emptyList()
        }
        return result
    }

    fun save(context: Context, notes: List<Note>) {
        val array = JSONArray()
        for (n in notes) {
            val o = JSONObject()
            o.put("id", n.id)
            o.put("text", n.text)
            o.put("color", n.color)
            o.put("created", n.createdAt)
            array.put(o)
        }
        prefs(context).edit().putString(KEY, array.toString()).apply()
    }
}
