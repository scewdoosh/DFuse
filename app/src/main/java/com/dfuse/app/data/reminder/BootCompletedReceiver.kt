package com.dfuse.app.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dfuse.app.data.local.AppDatabase
import com.dfuse.app.data.mapper.toDomain
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val tasks = AppDatabase.getInstance(context)
                    .taskDao()
                    .getAllTasksSnapshot()
                    .map { it.toDomain() }
                AlarmReminderScheduler(context).rescheduleAll(tasks)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
