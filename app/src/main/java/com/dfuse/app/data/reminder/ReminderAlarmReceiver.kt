package com.dfuse.app.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.dfuse.app.data.local.AppDatabase
import com.dfuse.app.data.mapper.toDomain
import com.dfuse.app.domain.model.RecurrenceType
import com.dfuse.app.domain.model.ReminderAlertType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMINDER_TRIGGER) return
        val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.getInstance(context).taskDao()
                val task = dao.getById(taskId)?.toDomain() ?: return@launch

                val reminder = task.reminder
                if (reminder != null && reminder.enabled) {
                    when (reminder.alertType) {
                        ReminderAlertType.NOTIFICATION -> {
                            ReminderNotifier.showTaskReminder(context, task)
                        }

                        ReminderAlertType.ALARM -> {
                            val alarmIntent = Intent(context, AlarmPlaybackService::class.java).apply {
                                action = AlarmPlaybackService.ACTION_START
                                putExtra(AlarmPlaybackService.EXTRA_TASK_ID, task.id)
                                putExtra(AlarmPlaybackService.EXTRA_TASK_TEXT, task.text)
                                putExtra(
                                    AlarmPlaybackService.EXTRA_ALARM_SOUND_ID,
                                    reminder.alarmSoundId
                                )
                            }
                            runCatching {
                                ContextCompat.startForegroundService(context, alarmIntent)
                            }.onFailure {
                                ReminderNotifier.showTaskReminder(context, task)
                            }
                        }
                    }

                    if (reminder.recurrence == RecurrenceType.ONCE) {
                        dao.updateReminder(
                            id = task.id,
                            reminder = reminder.copy(enabled = false),
                            updatedAt = System.currentTimeMillis()
                        )
                    } else {
                        AlarmReminderScheduler(context).schedule(task)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMINDER_TRIGGER = "com.dfuse.app.ACTION_REMINDER_TRIGGER"
        const val EXTRA_TASK_ID = "extra_task_id"
    }
}
