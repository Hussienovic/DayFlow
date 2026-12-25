package com.dayflow.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID

enum class TaskStatus { PENDING, COMPLETED, SKIPPED }

data class DayTask(
    val id: String,
    val title: String,
    val detail: String,
    val duration: String,
    val color: Long,
    val enabled: Boolean = true
)

object TaskData {
    private const val PREFS = "dayflow_state"
    private const val KEY_DAY = "logical_day"
    private const val KEY_TASKS = "custom_tasks"

    private val starterTasks = listOf(
        DayTask("university-study", "University study", "Your main focused study session", "2 hours", 0xFF8D78F6),
        DayTask("german", "German", "Learn new material and lightly review yesterday", "1 hour", 0xFF6D91F4),
        DayTask("university-review", "University review", "Review today's university material", "20 minutes", 0xFFB18AF4),
        DayTask("agency", "AI agency work", "Lead generation, strategy and client acquisition", "2 hours", 0xFF9A82E8)
    )

    fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun tasks(context: Context): List<DayTask> {
        val raw = prefs(context).getString(KEY_TASKS, null) ?: return starterTasks
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                DayTask(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    detail = o.optString("detail"),
                    duration = o.optString("duration"),
                    color = o.optLong("color", 0xFF8D78F6),
                    enabled = o.optBoolean("enabled", true)
                )
            }
        }.getOrDefault(starterTasks)
    }

    fun saveTasks(context: Context, tasks: List<DayTask>) {
        val array = JSONArray()
        tasks.forEach { task ->
            array.put(JSONObject().apply {
                put("id", task.id); put("title", task.title); put("detail", task.detail)
                put("duration", task.duration); put("color", task.color); put("enabled", task.enabled)
            })
        }
        prefs(context).edit().putString(KEY_TASKS, array.toString()).apply()
    }

    fun addTask(context: Context, title: String, detail: String, duration: String, color: Long) {
        val current = tasks(context)
        saveTasks(context, current + DayTask(UUID.randomUUID().toString(), title, detail, duration, color))
    }

    fun updateTask(context: Context, task: DayTask) {
        saveTasks(context, tasks(context).map { if (it.id == task.id) task else it })
    }

    fun deleteTask(context: Context, id: String) {
        saveTasks(context, tasks(context).filterNot { it.id == id })
    }

    fun logicalDate(now: LocalDateTime = LocalDateTime.now()): LocalDate =
        if (now.toLocalTime().isBefore(LocalTime.of(6, 0))) now.toLocalDate().minusDays(1)
        else now.toLocalDate()

    private fun statusKey(date: LocalDate, id: String) = "status_${date}_${id}"

    fun ensureFreshDay(context: Context) {
        val today = logicalDate().toString()
        val p = prefs(context)
        if (p.getString(KEY_DAY, null) != today) p.edit().putString(KEY_DAY, today).apply()
    }

    fun status(context: Context, id: String, date: LocalDate = logicalDate()): TaskStatus =
        runCatching { TaskStatus.valueOf(prefs(context).getString(statusKey(date, id), "PENDING")!!) }
            .getOrDefault(TaskStatus.PENDING)

    fun activeTasks(context: Context) = tasks(context).filter { it.enabled }

    fun currentIndex(context: Context): Int {
        ensureFreshDay(context)
        return activeTasks(context).indexOfFirst { status(context, it.id) == TaskStatus.PENDING }
            .let { if (it < 0) activeTasks(context).size else it }
    }

    fun setStatus(context: Context, index: Int, status: TaskStatus): Boolean {
        ensureFreshDay(context)
        val active = activeTasks(context)
        if (index !in active.indices || index != currentIndex(context)) return false
        prefs(context).edit().putString(statusKey(logicalDate(), active[index].id), status.name).apply()
        return true
    }

    fun completedCount(context: Context, date: LocalDate = logicalDate()) =
        activeTasks(context).count { status(context, it.id, date) == TaskStatus.COMPLETED }

    fun skippedCount(context: Context, date: LocalDate = logicalDate()) =
        activeTasks(context).count { status(context, it.id, date) == TaskStatus.SKIPPED }

    fun scheduleNextReset(context: Context) = ResetScheduler.schedule(context)
}
