package com.dayflow.app

import android.content.Context
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class TaskStatus { PENDING, COMPLETED, SKIPPED }

data class DayTask(val title: String, val detail: String, val duration: String)

object TaskData {
    val tasks = listOf(
        DayTask("University study", "Focused study session", "2 hours"),
        DayTask("German", "Learn new material and lightly review yesterday", "1 hour"),
        DayTask("Gym", "Training session (optional)", "Optional"),
        DayTask("University review", "Review today's university material", "20 minutes"),
        DayTask("AI agency", "Lead generation, strategy and client acquisition", "2 hours")
    )

    private const val PREFS = "dayflow_state"
    private const val KEY_DAY = "day_key"
    private const val KEY_INDEX = "current_index"

    fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun ensureFreshDay(context: Context) {
        val now = LocalDateTime.now()
        val logicalDay = if (now.toLocalTime().isBefore(LocalTime.of(6, 0)))
            now.toLocalDate().minusDays(1) else now.toLocalDate()
        val p = prefs(context)
        if (p.getString(KEY_DAY, null) != logicalDay.toString()) {
            p.edit().putString(KEY_DAY, logicalDay.toString()).putInt(KEY_INDEX, 0).apply()
            tasks.indices.forEach { p.edit().remove("status_$it").apply() }
        }
    }

    fun currentIndex(context: Context): Int {
        ensureFreshDay(context)
        return prefs(context).getInt(KEY_INDEX, 0).coerceIn(0, tasks.size)
    }

    fun status(context: Context, index: Int): TaskStatus =
        runCatching { TaskStatus.valueOf(prefs(context).getString("status_$index", "PENDING")!!) }
            .getOrDefault(TaskStatus.PENDING)

    fun setStatus(context: Context, index: Int, status: TaskStatus) {
        ensureFreshDay(context)
        prefs(context).edit().putString("status_$index", status.name)
            .putInt(KEY_INDEX, (index + 1).coerceAtMost(tasks.size)).apply()
    }

    fun completedCount(context: Context) = tasks.indices.count { status(context, it) == TaskStatus.COMPLETED }
    fun skippedCount(context: Context) = tasks.indices.count { status(context, it) == TaskStatus.SKIPPED }

    fun scheduleNextReset(context: Context) {
        ResetScheduler.schedule(context)
    }
}
