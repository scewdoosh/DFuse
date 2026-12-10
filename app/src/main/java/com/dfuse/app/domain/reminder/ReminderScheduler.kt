package com.dfuse.app.domain.reminder

import com.dfuse.app.domain.model.Task

/**
 * Abstraction for scheduling and cancelling task reminders.
 */
interface ReminderScheduler {
    fun schedule(task: Task)
    fun cancel(taskId: String)
    fun rescheduleAll(tasks: List<Task>)
}

object NoOpReminderScheduler : ReminderScheduler {
    override fun schedule(task: Task) = Unit
    override fun cancel(taskId: String) = Unit
    override fun rescheduleAll(tasks: List<Task>) = Unit
}
