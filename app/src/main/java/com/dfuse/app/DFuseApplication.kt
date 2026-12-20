package com.dfuse.app

import android.app.Application
import com.dfuse.app.data.local.AppDatabase
import com.dfuse.app.data.reminder.AlarmPlaybackService
import com.dfuse.app.data.reminder.AlarmReminderScheduler
import com.dfuse.app.data.reminder.ReminderNotifier
import com.dfuse.app.data.repository.TaskRepositoryImpl
import com.dfuse.app.domain.reminder.ReminderScheduler
import com.dfuse.app.domain.repository.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application entry point for DFuse.
 * Provides lazy singletons for local-first database, reminder scheduling, and repository access.
 */
class DFuseApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase by lazy {
        AppDatabase.getInstance(this)
    }

    val reminderScheduler: ReminderScheduler by lazy {
        AlarmReminderScheduler(this)
    }

    val taskRepository: TaskRepository by lazy {
        TaskRepositoryImpl(
            taskDao = database.taskDao(),
            reminderScheduler = reminderScheduler
        )
    }

    override fun onCreate() {
        super.onCreate()
        ReminderNotifier.ensureChannel(this)
        AlarmPlaybackService.ensureAlarmChannel(this)
        applicationScope.launch {
            taskRepository.rescheduleAllReminders()
        }
    }
}
