package com.dayflow.app

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object DayflowNotifications {
    private const val CHANNEL_ID = "dayflow_current_task"
    private const val NOTIFICATION_ID = 6106

    fun refresh(context: Context) {
        TaskData.ensureFreshDay(context)
        createChannel(context)
        val index = TaskData.currentIndex(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (index >= TaskData.tasks.size) {
            manager.cancel(NOTIFICATION_ID)
            return
        }
        val task = TaskData.tasks[index]
        val openIntent = PendingIntent.getActivity(
            context, 1, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val complete = action(context, index, "COMPLETE", 2)
        val skip = action(context, index, "SKIP", 3)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Up next · ${index + 1}/${TaskData.tasks.size}")
            .setContentText(task.title + " — " + task.duration)
            .setStyle(NotificationCompat.BigTextStyle().bigText("${task.title}\n${task.detail}\n${task.duration}"))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(android.R.drawable.checkbox_on_background, "Complete", complete)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Skip", skip)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun action(context: Context, index: Int, action: String, request: Int): PendingIntent {
        val intent = Intent(context, TaskActionReceiver::class.java)
            .putExtra("task_index", index).putExtra("task_action", action)
        return PendingIntent.getBroadcast(
            context, request, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "Current task", NotificationManager.IMPORTANCE_LOW)
            channel.description = "Keeps your current task visible so you don't forget it."
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }
}

object ResetScheduler {
    fun schedule(context: Context) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = LocalDateTime.now()
        val todayAtSix = now.toLocalDate().atTime(6, 0)
        val nextReset = if (now.isBefore(todayAtSix)) todayAtSix else todayAtSix.plusDays(1)
        val next = nextReset.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = PendingIntent.getBroadcast(
            context, 6107, Intent(context, ResetReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (Build.VERSION.SDK_INT >= 31 && !alarm.canScheduleExactAlarms()) {
                alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, intent)
            } else {
                alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, intent)
            }
        } catch (_: SecurityException) {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, intent)
        }
    }
}

class TaskActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val index = intent.getIntExtra("task_index", -1)
        val action = intent.getStringExtra("task_action")
        if (index in TaskData.tasks.indices && index == TaskData.currentIndex(context)) {
            val status = if (action == "SKIP") TaskStatus.SKIPPED else TaskStatus.COMPLETED
            TaskData.setStatus(context, index, status)
        }
        DayflowNotifications.refresh(context)
        TaskData.scheduleNextReset(context)
    }
}

class ResetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        TaskData.ensureFreshDay(context)
        DayflowNotifications.refresh(context)
        TaskData.scheduleNextReset(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        TaskData.ensureFreshDay(context)
        DayflowNotifications.refresh(context)
        TaskData.scheduleNextReset(context)
    }
}
