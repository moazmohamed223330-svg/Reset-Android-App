package com.example.myapplication

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.util.Calendar

data class PlannerTask(
    val title: String = "",
    val time: String = "", // "HH:mm" or empty
    val priority: String = "Medium",
    val points: Int = 0,
    val day: Int = -1, // -1 = General, otherwise the weekday index (0 = Saturday ... 6 = Friday)
    val done: Boolean = false,
    val id: String = "",
    val date: Long = -1, // Epoch day since 1970, -1 = old task without a date

    // Alert settings (all have defaults so old tasks keep working)
    val remindMinutes: Int = -1, // -1 = use the default from settings
    val alertsEnabled: Boolean = true,
    val lat: Double = 0.0, // 0 and 0 = no place
    val lng: Double = 0.0,
    val placeName: String = "",
    val radiusMeters: Int = 200,

    // Streak and points
    val doneAt: Long = 0L, // When the task was completed (millis), 0 = not yet
    val postponedCount: Int = 0, // How many times it was postponed
    val subtasks: List<Subtask> = emptyList() // Task steps (optional)
) {
    val hasPlace: Boolean get() = lat != 0.0 || lng != 0.0
    val isSplit: Boolean get() = subtasks.isNotEmpty()
    val doneSteps: Int get() = subtasks.count { it.done }
}

// A small step inside the task
data class Subtask(
    val title: String = "",
    val done: Boolean = false,
    val points: Int = 0,
    val doneAt: Long = 0L
)

// Date to epoch day and back
object DateUtil {
    private const val DAY_MS = 86_400_000L

    fun epochDay(c: Calendar): Long {
        val cal = Calendar.getInstance().apply {
            clear()
            set(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
        }
        val offset = cal.timeZone.getOffset(cal.timeInMillis)
        return Math.floorDiv(cal.timeInMillis + offset, DAY_MS)
    }

    fun toCalendar(epochDay: Long): Calendar {
        val utc = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * DAY_MS
        }
        return Calendar.getInstance().apply {
            clear()
            set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
        }
    }

    // Saturday = 0 ... Friday = 6
    fun weekdayIdx(c: Calendar): Int = c.get(Calendar.DAY_OF_WEEK) % 7
}

object TaskRepo {
    private val db = FirebaseFirestore.getInstance()

    private fun tasksCollection(): CollectionReference? {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return null
        return db.collection("users").document(uid).collection("tasks")
    }

    fun listen(onChange: (List<PlannerTask>) -> Unit): ListenerRegistration? {
        val col = tasksCollection() ?: return null
        return col.addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { d ->
                    d.toObject(PlannerTask::class.java)?.copy(id = d.id)
                }
                onChange(list)
            }
        }
    }

    fun add(task: PlannerTask) {
        tasksCollection()?.add(task)
    }

    fun update(task: PlannerTask) {
        if (task.id.isNotEmpty()) {
            tasksCollection()?.document(task.id)?.set(task)
        }
    }

    fun delete(id: String) {
        if (id.isNotEmpty()) {
            tasksCollection()?.document(id)?.delete()
        }
    }
}
