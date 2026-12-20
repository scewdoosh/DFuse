package com.dfuse.app.domain.reminder

import com.dfuse.app.domain.model.RecurrenceType
import com.dfuse.app.domain.model.ReminderConfig
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Pure Kotlin calculator for computing the next reminder trigger timestamp.
 */
object ReminderScheduleCalculator {
    fun nextTriggerAtMillis(
        config: ReminderConfig,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (!config.enabled) return null

        val now = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zoneId)
        val targetTime = LocalTime.of(config.hour, config.minute)

        return when (config.recurrence) {
            RecurrenceType.ONCE,
            RecurrenceType.DAILY -> {
                var candidate = now.toLocalDate().atTime(targetTime).atZone(zoneId)
                if (!candidate.isAfter(now)) {
                    candidate = candidate.plusDays(1)
                }
                candidate.toInstant().toEpochMilli()
            }

            RecurrenceType.WEEKLY -> {
                if (config.weekdays.isEmpty()) return null
                for (offsetDays in 0L..7L) {
                    val candidateDate = now.toLocalDate().plusDays(offsetDays)
                    if (candidateDate.dayOfWeek !in config.weekdays) continue
                    val candidate = candidateDate.atTime(targetTime).atZone(zoneId)
                    if (candidate.isAfter(now)) {
                        return candidate.toInstant().toEpochMilli()
                    }
                }
                null
            }
        }
    }
}
