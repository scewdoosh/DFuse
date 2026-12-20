package com.dfuse.app.domain.model

import java.time.DayOfWeek

enum class RecurrenceType {
    ONCE,
    DAILY,
    WEEKLY
}

/**
 * Structured reminder configuration for a task.
 */
data class ReminderConfig(
    val enabled: Boolean = true,
    val hour: Int = 9,
    val minute: Int = 0,
    val recurrence: RecurrenceType = RecurrenceType.DAILY,
    val weekdays: Set<DayOfWeek> = emptySet()
) {
    init {
        require(hour in 0..23) { "Hour must be in 0..23, was $hour" }
        require(minute in 0..59) { "Minute must be in 0..59, was $minute" }
    }

    fun formattedTime(): String = "%02d:%02d".format(hour, minute)

    fun toStorageString(): String {
        val enabledFlag = if (enabled) "1" else "0"
        val days = weekdays
            .sortedBy { it.value }
            .joinToString(",") { it.name }
        return "$enabledFlag|${formattedTime()}|${recurrence.name}|$days"
    }

    companion object {
        fun parse(raw: String?): ReminderConfig? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split("|")
            if (parts.size < 3) return null

            val enabled = when (parts[0]) {
                "1" -> true
                "0" -> false
                else -> return null
            }

            val timeParts = parts[1].split(":")
            if (timeParts.size != 2) return null
            val hour = timeParts[0].toIntOrNull()?.takeIf { it in 0..23 } ?: return null
            val minute = timeParts[1].toIntOrNull()?.takeIf { it in 0..59 } ?: return null

            val recurrence = runCatching { RecurrenceType.valueOf(parts[2]) }.getOrNull() ?: return null

            val daysRaw = parts.getOrNull(3).orEmpty()
            val weekdays = if (daysRaw.isBlank()) {
                emptySet()
            } else {
                daysRaw.split(",")
                    .mapNotNull { token -> runCatching { DayOfWeek.valueOf(token.trim()) }.getOrNull() }
                    .toSet()
            }

            return ReminderConfig(
                enabled = enabled,
                hour = hour,
                minute = minute,
                recurrence = recurrence,
                weekdays = weekdays
            )
        }
    }
}
