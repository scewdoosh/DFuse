package com.dfuse.app.domain

import com.dfuse.app.domain.model.DefaultAlarmSound
import com.dfuse.app.domain.model.RecurrenceType
import com.dfuse.app.domain.model.ReminderAlertType
import com.dfuse.app.domain.model.ReminderConfig
import com.dfuse.app.domain.reminder.ReminderScheduleCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderScheduleCalculatorTest {

    private val zone = ZoneId.of("UTC")

    @Test
    fun dailyReminder_schedulesLaterTodayWhenTimeNotPassed() {
        // Monday 2026-12-07 08:00 UTC
        val now = ZonedDateTime.of(2026, 12, 7, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        val config = ReminderConfig(enabled = true, hour = 9, minute = 30, recurrence = RecurrenceType.DAILY)

        val trigger = ReminderScheduleCalculator.nextTriggerAtMillis(config, now, zone)
        val expected = ZonedDateTime.of(2026, 12, 7, 9, 30, 0, 0, zone).toInstant().toEpochMilli()

        assertEquals(expected, trigger)
    }

    @Test
    fun dailyReminder_schedulesTomorrowWhenTimeAlreadyPassed() {
        // Monday 2026-12-07 10:00 UTC
        val now = ZonedDateTime.of(2026, 12, 7, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val config = ReminderConfig(enabled = true, hour = 9, minute = 30, recurrence = RecurrenceType.DAILY)

        val trigger = ReminderScheduleCalculator.nextTriggerAtMillis(config, now, zone)
        val expected = ZonedDateTime.of(2026, 12, 8, 9, 30, 0, 0, zone).toInstant().toEpochMilli()

        assertEquals(expected, trigger)
    }

    @Test
    fun weeklyReminder_schedulesNextSelectedWeekday() {
        // Monday 2026-12-07 10:00 UTC; selected: WEDNESDAY, FRIDAY at 09:00
        val now = ZonedDateTime.of(2026, 12, 7, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val config = ReminderConfig(
            enabled = true,
            hour = 9,
            minute = 0,
            recurrence = RecurrenceType.WEEKLY,
            weekdays = setOf(DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        )

        val trigger = ReminderScheduleCalculator.nextTriggerAtMillis(config, now, zone)
        val expected = ZonedDateTime.of(2026, 12, 9, 9, 0, 0, 0, zone).toInstant().toEpochMilli()

        assertEquals(expected, trigger)
    }

    @Test
    fun weeklyReminder_wrapsToNextWeekWhenTodaysTimePassed() {
        // Monday 2026-12-07 10:00 UTC; selected: MONDAY at 09:00 -> next Monday Dec 14
        val now = ZonedDateTime.of(2026, 12, 7, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val config = ReminderConfig(
            enabled = true,
            hour = 9,
            minute = 0,
            recurrence = RecurrenceType.WEEKLY,
            weekdays = setOf(DayOfWeek.MONDAY)
        )

        val trigger = ReminderScheduleCalculator.nextTriggerAtMillis(config, now, zone)
        val expected = ZonedDateTime.of(2026, 12, 14, 9, 0, 0, 0, zone).toInstant().toEpochMilli()

        assertEquals(expected, trigger)
    }

    @Test
    fun disabledReminder_returnsNull() {
        val now = ZonedDateTime.of(2026, 12, 7, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        val config = ReminderConfig(enabled = false, hour = 9, minute = 0, recurrence = RecurrenceType.DAILY)

        assertNull(ReminderScheduleCalculator.nextTriggerAtMillis(config, now, zone))
    }

    @Test
    fun reminderConfig_roundTripsStorageString() {
        val weekly = ReminderConfig(
            enabled = true,
            hour = 18,
            minute = 45,
            recurrence = RecurrenceType.WEEKLY,
            weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        )
        val parsed = ReminderConfig.parse(weekly.toStorageString())
        assertEquals(weekly, parsed)
    }

    @Test
    fun onceReminder_schedulesNextOccurrenceAndRoundTrips() {
        val nowBefore = ZonedDateTime.of(2026, 12, 7, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        val nowAfter = ZonedDateTime.of(2026, 12, 7, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val once = ReminderConfig(enabled = true, hour = 9, minute = 30, recurrence = RecurrenceType.ONCE)

        val todayExpected = ZonedDateTime.of(2026, 12, 7, 9, 30, 0, 0, zone).toInstant().toEpochMilli()
        val tomorrowExpected = ZonedDateTime.of(2026, 12, 8, 9, 30, 0, 0, zone).toInstant().toEpochMilli()

        assertEquals(todayExpected, ReminderScheduleCalculator.nextTriggerAtMillis(once, nowBefore, zone))
        assertEquals(tomorrowExpected, ReminderScheduleCalculator.nextTriggerAtMillis(once, nowAfter, zone))
        assertEquals(once, ReminderConfig.parse(once.toStorageString()))
    }

    @Test
    fun alarmConfig_roundTripsDefaultAndCustomSoundsAndParsesLegacy() {
        val alarmDefault = ReminderConfig(
            enabled = true,
            hour = 6,
            minute = 45,
            recurrence = RecurrenceType.DAILY,
            alertType = ReminderAlertType.ALARM,
            alarmSoundId = DefaultAlarmSound.EAS_ALERT.id
        )
        assertEquals(alarmDefault, ReminderConfig.parse(alarmDefault.toStorageString()))

        val alarmCustom = ReminderConfig(
            enabled = true,
            hour = 7,
            minute = 15,
            recurrence = RecurrenceType.ONCE,
            alertType = ReminderAlertType.ALARM,
            alarmSoundId = "content://media/external/audio/media/42",
            alarmSoundLabel = "My Ringtone.mp3"
        )
        assertEquals(alarmCustom, ReminderConfig.parse(alarmCustom.toStorageString()))
        assertEquals("My Ringtone.mp3", alarmCustom.resolvedAlarmLabel())

        val legacy = ReminderConfig.parse("1|09:30|WEEKLY|MONDAY,FRIDAY")
        assertEquals(ReminderAlertType.NOTIFICATION, legacy?.alertType)
        assertEquals(DefaultAlarmSound.DIGITAL_CLOCK.id, legacy?.alarmSoundId)
    }
}
