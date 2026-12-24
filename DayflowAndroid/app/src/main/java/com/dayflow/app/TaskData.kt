package com.dayflow.app

import android.content.Context
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class TaskStatus { PENDING, COMPLETED, SKIPPED }

data class DayTask(
    val title: String,
    val detail: String,
    val duration: String,
    val color: Long
)

object TaskData {
    val tasks = listOf(
        DayTask("Morning routine", "Get ready, breakfast and a calm start", "Start whenever you wake up", 0xFF8B9CF6),
        DayTask("University study", "Your most demanding focus session", "2 hours", 0xFF79A9F8),
        DayTask("Break & lunch", "Step away, eat and enjoy some free time", "Flexible", 0xFF8EC5A5),
        DayTask("German", "Learn something new and review yesterday lightly", "1 hour", 0xFFC09AEF),
        DayTask("Gym", "Training session", "Optional", 0xFFE6A66E),
        DayTask("Rest & shower", "Recover after training and refresh", "After the gym", 0xFF8EC8D2),
        DayTask("University review", "A short review of today's university material", "20 minutes", 0xFF91A9E8),
        DayTask("AI agency", "Lead generation, strategy and client acquisition", "2 hours", 0xFFE2A1B5)
    )

    private const val PREFS = "dayflow_state"
    private const val KEY_DAY = "logical_day"

    fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun logicalDate(now: LocalDateTime = LocalDateTime.now()): LocalDate =
        if (now.toLocalTime().isBefore(LocalTime.of(6, 0))) now.toLocalDate().minusDays(1)
        else now.toLocalDate()

    private fun statusKey(date: LocalDate, index: Int) = "status_${date}_${index}"

    fun ensureFreshDay(context: Context) {
        val today = logicalDate().toString()
        val p = prefs(context)
        if (p.getString(KEY_DAY, null) != today) {
            p.edit().putString(KEY_DAY, today).apply()
        }
    }

    fun status(context: Context, index: Int, date: LocalDate = logicalDate()): TaskStatus =
        runCatching {
            TaskStatus.valueOf(prefs(context).getString(statusKey(date, index), "PENDING")!!)
        }.getOrDefault(TaskStatus.PENDING)

    fun currentIndex(context: Context): Int {
        ensureFreshDay(context)
        return tasks.indices.firstOrNull { status(context, it) == TaskStatus.PENDING } ?: tasks.size
    }

    fun setStatus(context: Context, index: Int, status: TaskStatus): Boolean {
        ensureFreshDay(context)
        if (index !in tasks.indices || index != currentIndex(context)) return false
        val today = logicalDate()
        prefs(context).edit().putString(statusKey(today, index), status.name).apply()
        return true
    }

    fun completedCount(context: Context, date: LocalDate = logicalDate()) =
        tasks.indices.count { status(context, it, date) == TaskStatus.COMPLETED }

    fun skippedCount(context: Context, date: LocalDate = logicalDate()) =
        tasks.indices.count { status(context, it, date) == TaskStatus.SKIPPED }

    fun scheduleNextReset(context: Context) {
        ResetScheduler.schedule(context)
    }
}
