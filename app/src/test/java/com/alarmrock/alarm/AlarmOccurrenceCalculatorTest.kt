package com.alarmrock.alarm

import com.alarmrock.data.AlarmEntity
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmOccurrenceCalculatorTest {
    @Test
    fun oneTimeAlarmThatPassedMovesToTomorrow() {
        val now = calendar(day = Calendar.MONDAY, hour = 10, minute = 0)
        val alarm = AlarmEntity(hour = 9, minute = 30)

        val next = Calendar.getInstance().apply {
            timeInMillis = AlarmOccurrenceCalculator.nextOccurrence(alarm, now)
        }

        assertEquals(Calendar.TUESDAY, next.get(Calendar.DAY_OF_WEEK))
        assertEquals(9, next.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, next.get(Calendar.MINUTE))
    }

    @Test
    fun repeatingAlarmUsesNextConfiguredDay() {
        val now = calendar(day = Calendar.MONDAY, hour = 10, minute = 0)
        val alarm = AlarmEntity(hour = 9, minute = 30, repeatDays = "MON,WED")

        val next = Calendar.getInstance().apply {
            timeInMillis = AlarmOccurrenceCalculator.nextOccurrence(alarm, now)
        }

        assertEquals(Calendar.WEDNESDAY, next.get(Calendar.DAY_OF_WEEK))
        assertTrue(next.timeInMillis > now.timeInMillis)
    }

    @Test
    fun sameInstantSchedulesForLocalWallClockInEachTimezone() {
        val nowMillis = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2026, Calendar.MARCH, 1, 7, 0, 0)
        }.timeInMillis
        val alarm = AlarmEntity(hour = 8, minute = 0)
        val utcNow = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = nowMillis
        }
        val losAngelesNow = Calendar.getInstance(
            TimeZone.getTimeZone("America/Los_Angeles")
        ).apply {
            timeInMillis = nowMillis
        }

        val utcNext = AlarmOccurrenceCalculator.nextOccurrence(alarm, utcNow)
        val losAngelesNext = AlarmOccurrenceCalculator.nextOccurrence(alarm, losAngelesNow)
        val utcLocalHour = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcNext
        }.get(Calendar.HOUR_OF_DAY)
        val losAngelesLocalHour = Calendar.getInstance(
            TimeZone.getTimeZone("America/Los_Angeles")
        ).apply {
            timeInMillis = losAngelesNext
        }.get(Calendar.HOUR_OF_DAY)

        assertEquals(8, utcLocalHour)
        assertEquals(8, losAngelesLocalHour)
        assertTrue(utcNext != losAngelesNext)
    }

    private fun calendar(day: Int, hour: Int, minute: Int): Calendar =
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
}
