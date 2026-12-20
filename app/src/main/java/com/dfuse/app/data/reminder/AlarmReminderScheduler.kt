package com.dfuse.app.data.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.dfuse.app.MainActivity
import com.dfuse.app.domain.model.ReminderAlertType
import com.dfuse.app.domain.model.Task
import com.dfuse.app.domain.reminder.ReminderScheduleCalculator
import com.dfuse.app.domain.reminder.ReminderScheduler

class AlarmReminderScheduler(
    private val context: Context,
    private val nowProvider: () -> Long = { System.currentTimeMillis() }
) : ReminderScheduler {

    private val alarmManager: AlarmManager?
        get() = context.getSystemService(AlarmManager::class.java)

    override fun schedule(task: Task) {
        val config = task.reminder
        if (config == null || !config.enabled) {
            cancel(task.id)
            return
        }

        val triggerAtMillis = ReminderScheduleCalculator.nextTriggerAtMillis(
            config = config,
            nowMillis = nowProvider()
        )
        if (triggerAtMillis == null) {
            cancel(task.id)
            return
        }

        val manager = alarmManager ?: return
        val pendingIntent = buildPendingIntent(
            taskId = task.id,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ) ?: return

        // Replace any previous schedule for this task to prevent duplicate alarms
        manager.cancel(pendingIntent)

        val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        if (config.alertType == ReminderAlertType.ALARM && canUseExact) {
            val showIntent = PendingIntent.getActivity(
                context,
                task.id.hashCode(),
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            manager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                pendingIntent
            )
        } else if (canUseExact) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    override fun cancel(taskId: String) {
        val manager = alarmManager ?: return
        val pendingIntent = buildPendingIntent(
            taskId = taskId,
            flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        manager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    override fun rescheduleAll(tasks: List<Task>) {
        for (task in tasks) {
            val reminder = task.reminder
            if (reminder != null && reminder.enabled) {
                schedule(task)
            } else {
                cancel(task.id)
            }
        }
    }

    private fun buildPendingIntent(taskId: String, flags: Int): PendingIntent? {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_REMINDER_TRIGGER
            data = Uri.parse("dfuse://reminder/$taskId")
            putExtra(ReminderAlarmReceiver.EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(context, taskId.hashCode(), intent, flags)
    }
}
