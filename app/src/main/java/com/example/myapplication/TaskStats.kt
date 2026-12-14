package com.example.myapplication

import java.util.Calendar

// All streak, points and weekly report math
object TaskStats {

    // Epoch day from a millis timestamp
    fun dayOf(millis: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return DateUtil.epochDay(cal)
    }

    fun today(): Long = DateUtil.epochDay(Calendar.getInstance())

    // Points of a normal task: what you set, or 10 when zero
    fun taskPoints(task: PlannerTask): Int = if (task.points > 0) task.points else 10

    // Total task points: a split task = the sum of its step points
    fun totalPoints(task: PlannerTask): Int =
        if (task.isSplit) task.subtasks.sumOf { it.points } else taskPoints(task)

    // Points earned on a given day
    fun pointsOn(tasks: List<PlannerTask>, day: Long): Int {
        var total = 0
        for (task in tasks) {
            if (task.isSplit) {
                for (step in task.subtasks) {
                    if (step.done && step.doneAt > 0 && dayOf(step.doneAt) == day) total += step.points
                }
            } else {
                if (task.done && task.doneAt > 0 && dayOf(task.doneAt) == day) total += taskPoints(task)
            }
        }
        return total
    }

    // Today points
    fun pointsToday(tasks: List<PlannerTask>): Int = pointsOn(tasks, today())

    // Streak: consecutive days with at least one completed task.
    // If nothing is done yet today we count from yesterday so the streak does not break before you start.
    fun streak(tasks: List<PlannerTask>): Int {
        val days = HashSet<Long>()
        for (task in tasks) {
            if (task.isSplit) {
                for (step in task.subtasks) {
                    if (step.done && step.doneAt > 0) days.add(dayOf(step.doneAt))
                }
            } else if (task.done && task.doneAt > 0) {
                days.add(dayOf(task.doneAt))
            }
        }
        if (days.isEmpty()) return 0

        var cursor = today()
        if (!days.contains(cursor)) cursor -= 1

        var count = 0
        while (days.contains(cursor)) {
            count += 1
            cursor -= 1
        }
        return count
    }

    // First and last day of a week (0 = current, -1 = last, 1 = next)
    // Week runs Saturday to Friday
    fun weekRange(offset: Int): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        val todayIdx = cal.get(Calendar.DAY_OF_WEEK) % 7
        cal.add(Calendar.DAY_OF_MONTH, -todayIdx + offset * 7)
        val start = DateUtil.epochDay(cal)
        return Pair(start, start + 6)
    }

    // Points for each day of a given week
    fun weekPoints(tasks: List<PlannerTask>, offset: Int): List<Pair<Long, Int>> {
        val (start, _) = weekRange(offset)
        return (0..6).map { i -> Pair(start + i, pointsOn(tasks, start + i)) }
    }

    // Most postponed task
    fun mostPostponed(tasks: List<PlannerTask>): PlannerTask? =
        tasks.filter { it.postponedCount > 0 }.maxByOrNull { it.postponedCount }

    // Tasks of a given week, sorted by date and time
    fun tasksInWeek(tasks: List<PlannerTask>, offset: Int): List<PlannerTask> {
        val (start, end) = weekRange(offset)
        return tasks
            .filter { it.date in start..end && !it.done }
            .sortedWith(compareBy({ it.date }, { it.time }))
    }
}
